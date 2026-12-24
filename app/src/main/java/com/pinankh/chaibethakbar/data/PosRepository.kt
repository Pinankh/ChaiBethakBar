package com.pinankh.chaibethakbar.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.SetOptions
import com.pinankh.chaibethakbar.model.MenuItem
import com.pinankh.chaibethakbar.model.OutletConfig
import com.pinankh.chaibethakbar.model.PosOrder
import com.pinankh.chaibethakbar.model.TableModel
import com.pinankh.chaibethakbar.model.Category
import com.pinankh.chaibethakbar.model.InventoryItem
import com.pinankh.chaibethakbar.model.Supplier
import com.google.firebase.firestore.Query
import com.pinankh.chaibethakbar.util.TaxCalculator
import com.pinankh.chaibethakbar.model.Purchase
import com.pinankh.chaibethakbar.model.PurchaseLine
import com.pinankh.chaibethakbar.model.StockMovement
import com.pinankh.chaibethakbar.model.Recipe
import com.pinankh.chaibethakbar.model.RecipeIngredient
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

class PosRepository private constructor(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    companion object {
        @Volatile
        private var instance: PosRepository? = null

        fun getInstance(): PosRepository {
            return instance ?: synchronized(this) {
                instance ?: PosRepository().also { repo ->
                    repo.configureFirestore()
                    instance = repo
                }
            }
        }
    }

    private fun configureFirestore() {
        try {
            val settings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                .build()
            db.firestoreSettings = settings
        } catch (_: Exception) {
            // Already configured or initialized
        }
    }

    // ------------------------------------------------------------------
    // Real-time Flow Listeners
    // ------------------------------------------------------------------

    fun getOutletConfigFlow(): Flow<OutletConfig?> = callbackFlow {
        val listener = db.collection("outlet_config").document("default")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(null)
                    return@addSnapshotListener
                }
                val config = snapshot?.toObject(OutletConfig::class.java)
                trySend(config)
            }
        awaitClose { listener.remove() }
    }

    fun getTablesFlow(): Flow<List<TableModel>> = callbackFlow {
        val listener = db.collection("tables")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val tables = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(TableModel::class.java)
                } ?: emptyList()
                trySend(tables)
            }
        awaitClose { listener.remove() }
    }

    fun getMenuFlow(): Flow<List<MenuItem>> = callbackFlow {
        val listener = db.collection("menu_items")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val items = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(MenuItem::class.java)
                }?.sortedBy { it.sortOrder } ?: emptyList()
                trySend(items)
            }
        awaitClose { listener.remove() }
    }

    fun getActiveOrderFlow(orderId: String): Flow<PosOrder?> = callbackFlow {
        val listener = if (orderId.isBlank()) {
            trySend(null)
            null
        } else {
            db.collection("orders").document(orderId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(null)
                        return@addSnapshotListener
                    }
                    val order = snapshot?.toObject(PosOrder::class.java)
                    trySend(order)
                }
        }
        awaitClose { listener?.remove() }
    }

    fun getActiveTakeawayOrdersFlow(): Flow<List<PosOrder>> = callbackFlow {
        val listener = db.collection("orders")
            .whereEqualTo("orderType", "TAKEAWAY")
            .whereIn("status", listOf("OPEN", "PAID"))
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val orders = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(PosOrder::class.java)
                }?.filter { order ->
                    order.status == "OPEN" || (order.status == "PAID" && order.handoverStatus == "PREPARING")
                }?.sortedBy { it.tokenNo } ?: emptyList()
                trySend(orders)
            }
        awaitClose { listener.remove() }
    }

    fun getDailyOrdersFlow(dateString: String): Flow<List<PosOrder>> = callbackFlow {
        val listener = db.collection("orders")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val orders = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(PosOrder::class.java)
                }?.filter { order ->
                    if (dateString.isBlank()) true
                    else {
                        val timestamp = order.closedAt ?: order.createdAt
                        if (timestamp != null) {
                            val istDate = Instant.ofEpochSecond(timestamp.seconds)
                                .atZone(ZoneId.of("Asia/Kolkata"))
                                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                            istDate == dateString
                        } else {
                            val todayIST = LocalDate.now(ZoneId.of("Asia/Kolkata"))
                                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                            todayIST == dateString
                        }
                    }
                }?.sortedByDescending { (it.closedAt ?: it.createdAt)?.seconds ?: Long.MAX_VALUE } ?: emptyList()
                trySend(orders)
            }
        awaitClose { listener.remove() }
    }

    // ------------------------------------------------------------------
    // Purchase and Stock Movement Operations
    // ------------------------------------------------------------------

    fun getPurchasesFlow(): Flow<List<Purchase>> = callbackFlow {
        val listener = db.collection("purchases")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val purchases = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Purchase::class.java)
                } ?: emptyList()
                trySend(purchases)
            }
        awaitClose { listener.remove() }
    }

    suspend fun saveDraftPurchase(purchase: Purchase): String {
        val ref = if (purchase.purchaseId.isBlank()) {
            db.collection("purchases").document()
        } else {
            db.collection("purchases").document(purchase.purchaseId)
        }
        val purchaseToSave = purchase.copy(
            purchaseId = ref.id,
            status = "DRAFT",
            updatedAt = Timestamp.now()
        )
        ref.set(purchaseToSave, SetOptions.merge()).await()
        return ref.id
    }

    suspend fun postPurchase(purchase: Purchase) {
        require(purchase.purchaseId.isNotBlank()) { "Purchase ID cannot be empty" }
        
        val purchaseRef = db.collection("purchases").document(purchase.purchaseId)
        
        // 1. Pre-flight state verification
        val currentSnap = purchaseRef.get().await()
        val currentStatus = currentSnap.toObject(Purchase::class.java)?.status ?: "DRAFT"
        
        if (currentStatus == "POSTED") return // Already posted, skip
        if (currentStatus == "CANCELLED") throw IllegalStateException("Cannot post a CANCELLED purchase")
        require(currentStatus == "DRAFT") { "Only DRAFT purchases can be posted" }

        // Use a batch to post the purchase and create stock movements atomically
        val batch = db.batch()
        
        // LIMITATION DOCUMENTATION (Phase 10):
        // This client-side WriteBatch does not guarantee exactly-once posting across concurrent devices
        // if the purchase line IDs differ (e.g., Device A and B both edit the draft uniquely and post).
        // However, if the line IDs are identical (e.g., standard retry or exact duplicate concurrent click),
        // the deterministic Stock Movement IDs combined with the `allow update: if false` security rule 
        // effectively block the duplicate batch at the Firestore rules level.
        // For absolute atomic guarantees regardless of client edits, a backend Cloud Function or
        // server-side transaction is required.

        val postedAt = Timestamp.now()
        
        val postedPurchase = purchase.copy(
            status = "POSTED",
            updatedAt = postedAt,
            postedAt = postedAt
        )
        
        batch.set(purchaseRef, postedPurchase, SetOptions.merge())
        
        purchase.items.forEach { line ->
            val movementId = "${purchase.purchaseId}_${line.lineId}_IN"
            val movementRef = db.collection("stock_movements").document(movementId)
            val movement = StockMovement(
                movementId = movementId,
                inventoryItemId = line.inventoryItemId,
                purchaseId = purchase.purchaseId,
                movementType = "PURCHASE_IN",
                quantityBaseUnits = line.baseQuantity,
                itemSnapshotName = line.inventoryItemName,
                baseUnit = line.baseUnit,
                operationTimestamp = postedAt
            )
            batch.set(movementRef, movement)
        }
        
        try {
            batch.commit().await()
        } catch (e: Exception) {
            // 2. Post-flight verification for unknown/failed results
            val verifySnap = purchaseRef.get().await()
            if (verifySnap.getString("status") == "POSTED") {
                // The operation actually succeeded (e.g. response was lost, or concurrent identical batch succeeded)
                return 
            }
            throw e
        }
    }

    suspend fun cancelPurchase(purchaseId: String) {
        val purchaseRef = db.collection("purchases").document(purchaseId)
        
        // 1. Pre-flight state verification
        val purchaseSnapshot = purchaseRef.get().await()
        val purchase = purchaseSnapshot.toObject(Purchase::class.java)
            ?: throw IllegalStateException("Purchase not found")
            
        if (purchase.status == "CANCELLED") return // Already cancelled, skip
        if (purchase.status == "DRAFT") throw IllegalStateException("Cannot cancel a DRAFT purchase")
        require(purchase.status == "POSTED") { "Only POSTED purchases can be cancelled" }
        
        val batch = db.batch()
        val cancelledAt = Timestamp.now()
        
        batch.update(
            purchaseRef,
            mapOf(
                "status" to "CANCELLED",
                "updatedAt" to cancelledAt,
                "cancelledAt" to cancelledAt
            )
        )
        
        purchase.items.forEach { line ->
            val movementId = "${purchase.purchaseId}_${line.lineId}_REV"
            val movementRef = db.collection("stock_movements").document(movementId)
            val movement = StockMovement(
                movementId = movementId,
                inventoryItemId = line.inventoryItemId,
                purchaseId = purchase.purchaseId,
                movementType = "PURCHASE_REVERSAL_OUT",
                quantityBaseUnits = line.baseQuantity,
                itemSnapshotName = line.inventoryItemName,
                baseUnit = line.baseUnit,
                operationTimestamp = cancelledAt
            )
            batch.set(movementRef, movement)
        }
        
        try {
            batch.commit().await()
        } catch (e: Exception) {
            // 2. Post-flight verification for unknown/failed results
            val verifySnap = purchaseRef.get().await()
            if (verifySnap.getString("status") == "CANCELLED") {
                return 
            }
            throw e
        }
    }

    // ------------------------------------------------------------------
    // Offline-Safe WriteBatch Operations (No Transactions, No Deletions)
    // ------------------------------------------------------------------

    suspend fun openTable(tableId: String, tableLabel: String): String {
        val newOrderRef = db.collection("orders").document()
        val newOrderId = newOrderRef.id

        val newOrder = PosOrder(
            id = newOrderId,
            orderType = "DINE_IN",
            tokenNo = 0,
            customerName = "",
            billNo = "",
            tableId = tableId,
            tableLabel = tableLabel,
            status = "OPEN",
            handoverStatus = "",
            items = emptyList(),
            subtotalPaise = 0L,
            parcelChargePaise = 0L,
            discountPaise = 0L,
            discountReason = "",
            cgstPaise = 0L,
            sgstPaise = 0L,
            vatPaise = 0L,
            roundOffPaise = 0L,
            totalPaise = 0L,
            paymentMode = "",
            cancelReason = "",
            createdAt = Timestamp.now()
        )

        val batch = db.batch()
        batch.set(newOrderRef, newOrder)

        val tableRef = db.collection("tables").document(tableId)
        batch.update(
            tableRef, mapOf(
                "status" to "OCCUPIED",
                "activeOrderId" to newOrderId,
                "activeTotalPaise" to 0L,
                "openedAt" to Timestamp.now()
            )
        )

        batch.commit().await()
        return newOrderId
    }

    suspend fun createTakeawayOrder(
        customerName: String = "",
        parcelChargePaise: Long = 0L
    ): String {
        val todayIST = LocalDate.now(ZoneId.of("Asia/Kolkata"))
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))

        val configRef = db.collection("outlet_config").document("default")
        val configDoc = try {
            configRef.get().await().toObject(OutletConfig::class.java)
        } catch (_: Exception) {
            null
        }

        val lastDate = configDoc?.dailyTokenDate ?: ""
        val lastToken = configDoc?.lastTokenNumber ?: 0

        val newTokenNo = if (lastDate == todayIST) lastToken + 1 else 1
        val tokenLabel = String.format(Locale.US, "Parcel #%02d", newTokenNo)

        val newOrderRef = db.collection("orders").document()
        val newOrderId = newOrderRef.id

        val newOrder = PosOrder(
            id = newOrderId,
            orderType = "TAKEAWAY",
            tokenNo = newTokenNo,
            customerName = customerName,
            billNo = "",
            tableId = "",
            tableLabel = tokenLabel,
            status = "OPEN",
            handoverStatus = "PREPARING",
            items = emptyList(),
            subtotalPaise = 0L,
            parcelChargePaise = parcelChargePaise,
            discountPaise = 0L,
            discountReason = "",
            cgstPaise = 0L,
            sgstPaise = 0L,
            vatPaise = 0L,
            roundOffPaise = 0L,
            totalPaise = parcelChargePaise,
            paymentMode = "",
            cancelReason = "",
            createdAt = Timestamp.now()
        )

        val batch = db.batch()

        batch.set(
            configRef, mapOf(
                "dailyTokenDate" to todayIST,
                "lastTokenNumber" to newTokenNo
            ), SetOptions.merge()
        )

        batch.set(newOrderRef, newOrder)
        batch.commit().await()
        return newOrderId
    }

    suspend fun updateOrder(order: PosOrder) {
        val calc = TaxCalculator.calculate(order.items, order.parcelChargePaise, order.discountPaise)
        val updatedOrder = order.copy(
            subtotalPaise = calc.subtotalPaise,
            parcelChargePaise = calc.parcelChargePaise,
            discountPaise = calc.discountPaise,
            cgstPaise = calc.cgstPaise,
            sgstPaise = calc.sgstPaise,
            vatPaise = calc.vatPaise,
            roundOffPaise = calc.roundOffPaise,
            totalPaise = calc.totalPaise
        )

        val batch = db.batch()
        val orderRef = db.collection("orders").document(order.id)
        batch.set(orderRef, updatedOrder)

        if (order.orderType == "DINE_IN" && order.tableId.isNotEmpty()) {
            val tableRef = db.collection("tables").document(order.tableId)
            batch.update(tableRef, "activeTotalPaise", calc.totalPaise)
        }

        batch.commit().await()
    }

    suspend fun markSentToKitchen(orderId: String) {
        val orderRef = db.collection("orders").document(orderId)
        val doc = orderRef.get().await()
        val order = doc.toObject(PosOrder::class.java) ?: return
        val updatedItems = order.items.map { it.copy(sentQty = it.qty) }

        val batch = db.batch()
        batch.update(orderRef, "items", updatedItems)
        batch.commit().await()
    }

    suspend fun markTableBilled(tableId: String, orderId: String = "") {
        val batch = db.batch()
        val tableRef = db.collection("tables").document(tableId)
        batch.update(tableRef, "status", "BILLED")
        batch.commit().await()
    }

    suspend fun shiftTable(fromTableId: String, toTableId: String, orderId: String) {
        val fromTableRef = db.collection("tables").document(fromTableId)
        val toTableRef = db.collection("tables").document(toTableId)
        val orderRef = db.collection("orders").document(orderId)

        val fromTableDoc = fromTableRef.get().await()
        val toTableDoc = toTableRef.get().await()

        val fromTable = fromTableDoc.toObject(TableModel::class.java)
        val toTable = toTableDoc.toObject(TableModel::class.java) ?: return

        val batch = db.batch()

        // Clear source table
        batch.update(
            fromTableRef, mapOf(
                "status" to "AVAILABLE",
                "activeOrderId" to "",
                "activeTotalPaise" to 0L,
                "openedAt" to null
            )
        )

        // Occupy target table
        batch.update(
            toTableRef, mapOf(
                "status" to "OCCUPIED",
                "activeOrderId" to orderId,
                "activeTotalPaise" to (fromTable?.activeTotalPaise ?: 0L),
                "openedAt" to (fromTable?.openedAt ?: Timestamp.now())
            )
        )

        // Update order with new table ID & label
        batch.update(
            orderRef, mapOf(
                "tableId" to toTableId,
                "tableLabel" to toTable.label
            )
        )

        batch.commit().await()
    }

    suspend fun settleOrder(
        orderId: String,
        paymentMode: String,
        isHandedOver: Boolean = false
    ) {
        require(paymentMode == "ONLINE" || paymentMode == "CASH") {
            "Payment mode must strictly be ONLINE or CASH"
        }

        val configRef = db.collection("outlet_config").document("default")
        val configDoc = try {
            configRef.get().await().toObject(OutletConfig::class.java)
        } catch (_: Exception) {
            null
        }

        val prefix = configDoc?.billPrefix?.takeIf { it.isNotBlank() } ?: "CBB"
        val nowIst = Instant.now().atZone(ZoneId.of("Asia/Kolkata"))
        val dateStr = nowIst.format(DateTimeFormatter.ofPattern("yyMMdd"))
        val timeStr = nowIst.format(DateTimeFormatter.ofPattern("HHmmss"))
        val shortId = UUID.randomUUID().toString().take(4).uppercase(Locale.US)
        val generatedBillNo = "$prefix-$dateStr-$timeStr-$shortId"

        val orderRef = db.collection("orders").document(orderId)
        val orderDoc = orderRef.get().await()
        val order = orderDoc.toObject(PosOrder::class.java) ?: return

        if (order.status == "PAID") {
            throw IllegalStateException("Order '${order.id}' is already settled.")
        }
        if (order.status == "CANCELLED") {
            throw IllegalStateException("Cannot settle a cancelled order.")
        }

        val ownerId = FirebaseAuth.getInstance().currentUser?.uid ?: ""

        // Fetch recipes for ingredient calculation
        val recipesSnapshot = db.collection("recipes").get().await()
        val recipesMap = recipesSnapshot.toObjects(Recipe::class.java).associateBy { it.menuItemId }

        data class AggregatedReq(
            val inventoryItemId: String,
            val itemName: String,
            val baseUnit: String,
            var totalQty: Long,
            val recipeId: String,
            val recipeVersion: Int
        )
        val aggregatedRequirements = mutableMapOf<String, AggregatedReq>()

        for (item in order.items) {
            if (item.qty <= 0) continue
            val recipe = recipesMap[item.menuItemId]
            if (recipe != null) {
                if (!recipe.isActive) {
                    throw IllegalStateException("Recipe for '${item.name}' is inactive.")
                }
                for (ingredient in recipe.ingredients) {
                    if (ingredient.quantityBaseUnits <= 0) {
                        throw IllegalStateException("Invalid ingredient quantity in recipe for '${item.name}'.")
                    }
                    val reqQty = Math.multiplyExact(ingredient.quantityBaseUnits, item.qty.toLong())
                    val existing = aggregatedRequirements[ingredient.inventoryItemId]
                    if (existing != null) {
                        existing.totalQty = Math.addExact(existing.totalQty, reqQty)
                    } else {
                        aggregatedRequirements[ingredient.inventoryItemId] = AggregatedReq(
                            inventoryItemId = ingredient.inventoryItemId,
                            itemName = ingredient.inventoryItemNameSnapshot,
                            baseUnit = ingredient.baseUnitSnapshot,
                            totalQty = reqQty,
                            recipeId = recipe.recipeId,
                            recipeVersion = recipe.version
                        )
                    }
                }
            }
        }

        val batch = db.batch()

        val orderUpdates = mutableMapOf<String, Any>(
            "status" to "PAID",
            "paymentMode" to paymentMode,
            "billNo" to generatedBillNo,
            "closedAt" to Timestamp.now()
        )

        if (order.orderType == "TAKEAWAY" && isHandedOver) {
            orderUpdates["handoverStatus"] = "HANDED_OVER"
        }

        batch.update(orderRef, orderUpdates)

        if (order.orderType == "DINE_IN" && order.tableId.isNotEmpty()) {
            val tableRef = db.collection("tables").document(order.tableId)
            batch.update(
                tableRef, mapOf(
                    "status" to "AVAILABLE",
                    "activeOrderId" to "",
                    "activeTotalPaise" to 0L,
                    "openedAt" to null
                )
            )
        }

        val operationTimestamp = Timestamp.now()
        for ((invId, req) in aggregatedRequirements) {
            val movementId = "saleout_${orderId}_$invId"
            val movementRef = db.collection("stock_movements").document(movementId)
            val movement = StockMovement(
                movementId = movementId,
                inventoryItemId = invId,
                movementType = "SALE_OUT",
                quantityBaseUnits = req.totalQty,
                itemSnapshotName = req.itemName,
                baseUnit = req.baseUnit,
                reason = "SALE_CONSUMPTION",
                ownerId = ownerId,
                operationTimestamp = operationTimestamp,
                orderId = orderId,
                recipeId = req.recipeId,
                recipeVersion = req.recipeVersion
            )
            batch.set(movementRef, movement)
        }

        try {
            batch.commit().await()
        } catch (e: Exception) {
            val verifySnap = orderRef.get().await()
            if (verifySnap.getString("status") == "PAID") {
                return
            }
            throw e
        }
    }

    suspend fun reverseOrder(orderId: String, reason: String) {
        val orderRef = db.collection("orders").document(orderId)
        val orderDoc = orderRef.get().await()
        val order = orderDoc.toObject(PosOrder::class.java) ?: throw IllegalStateException("Order not found")

        if (order.status != "PAID") {
            throw IllegalStateException("Only PAID orders can be reversed.")
        }

        val ownerId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
        val reversedAt = Timestamp.now()

        val movementsQuery = db.collection("stock_movements")
            .whereEqualTo("orderId", orderId)
            .whereEqualTo("movementType", "SALE_OUT")
            .get()
            .await()

        val batch = db.batch()

        batch.update(
            orderRef, mapOf(
                "status" to "CANCELLED",
                "cancelReason" to "Reversed: $reason",
                "closedAt" to reversedAt
            )
        )

        for (doc in movementsQuery.documents) {
            val move = doc.toObject(StockMovement::class.java) ?: continue
            val revMovementId = "salerev_${orderId}_${move.inventoryItemId}"
            val revRef = db.collection("stock_movements").document(revMovementId)
            val revMovement = StockMovement(
                movementId = revMovementId,
                inventoryItemId = move.inventoryItemId,
                movementType = "SALE_REVERSAL_IN",
                quantityBaseUnits = move.quantityBaseUnits,
                itemSnapshotName = move.itemSnapshotName,
                baseUnit = move.baseUnit,
                reason = "SALE_REVERSAL: $reason",
                orderId = orderId,
                recipeId = move.recipeId,
                recipeVersion = move.recipeVersion,
                ownerId = ownerId,
                operationTimestamp = reversedAt
            )
            batch.set(revRef, revMovement)
        }

        batch.commit().await()
    }

    // --- Recipes ---

    fun observeRecipes(): Flow<List<Recipe>> = callbackFlow {
        val listener = db.collection("recipes")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val recipes = snapshot?.toObjects(Recipe::class.java) ?: emptyList()
                trySend(recipes)
            }
        awaitClose { listener.remove() }
    }

    suspend fun saveRecipe(recipe: Recipe) {
        val recipeId = if (recipe.recipeId.isBlank()) {
            db.collection("recipes").document().id
        } else {
            recipe.recipeId
        }

        val recipeRef = db.collection("recipes").document(recipeId)
        val ownerId = FirebaseAuth.getInstance().currentUser?.uid ?: ""

        val existingDoc = recipeRef.get().await()
        val existingRecipe = existingDoc.toObject(Recipe::class.java)

        val newVersion = if (existingRecipe != null) existingRecipe.version + 1 else recipe.version.coerceAtLeast(1)
        val now = Timestamp.now()

        val finalRecipe = recipe.copy(
            recipeId = recipeId,
            version = newVersion,
            createdAt = existingRecipe?.createdAt ?: now,
            updatedAt = now,
            ownerId = ownerId.takeIf { it.isNotBlank() } ?: existingRecipe?.ownerId.orEmpty()
        )

        recipeRef.set(finalRecipe, SetOptions.merge()).await()
    }

    suspend fun deleteRecipe(recipeId: String) {
        val movements = db.collection("stock_movements")
            .whereEqualTo("recipeId", recipeId)
            .limit(1)
            .get()
            .await()

        if (!movements.isEmpty) {
            throw IllegalStateException("Cannot delete recipe because it has been used in settled order consumption records.")
        }

        db.collection("recipes").document(recipeId).delete().await()
    }

    suspend fun markParcelHandedOver(orderId: String) {
        val batch = db.batch()
        val orderRef = db.collection("orders").document(orderId)
        batch.update(orderRef, "handoverStatus", "HANDED_OVER")
        batch.commit().await()
    }

    suspend fun cancelOrder(orderId: String, cancelReason: String) {
        val orderRef = db.collection("orders").document(orderId)
        val orderDoc = orderRef.get().await()
        val order = orderDoc.toObject(PosOrder::class.java) ?: return

        val batch = db.batch()

        batch.update(
            orderRef, mapOf(
                "status" to "CANCELLED",
                "cancelReason" to cancelReason,
                "closedAt" to Timestamp.now()
            )
        )

        if (order.tableId.isNotEmpty()) {
            val tableRef = db.collection("tables").document(order.tableId)
            batch.update(
                tableRef, mapOf(
                    "status" to "AVAILABLE",
                    "activeOrderId" to "",
                    "activeTotalPaise" to 0L,
                    "openedAt" to null
                )
            )
        }

        batch.commit().await()
    }

    suspend fun seedDemoOutlet() {
        val batch = db.batch()

        // 1. Outlet Config
        val configRef = db.collection("outlet_config").document("default")
        val config = OutletConfig(
            id = "default",
            outletName = "Chai Bathak Bar",
            addressLine1 = "12, Main Street, Near City Park",
            cityPincode = "Ahmedabad, 380015",
            phone = "+91 98765 43210",
            gstin = "24AAAAA0000A1Z5",
            fssaiNo = "10020021000123",
            billPrefix = "CBB",
            defaultParcelChargePaise = 1000L,
            dailyTokenDate = "",
            lastTokenNumber = 0
        )
        batch.set(configRef, config, SetOptions.merge())

        // 2. Demo Tables
        val demoTables = listOf(
            TableModel("T1", "Table 1", "Indoor", 4, "AVAILABLE"),
            TableModel("T2", "Table 2", "Indoor", 2, "AVAILABLE"),
            TableModel("T3", "Table 3", "Indoor", 4, "AVAILABLE"),
            TableModel("T4", "Table 4", "Patio", 4, "AVAILABLE"),
            TableModel("T5", "Table 5", "Patio", 6, "AVAILABLE"),
            TableModel("B1", "Bar 1", "Counter", 2, "AVAILABLE")
        )
        for (t in demoTables) {
            val tRef = db.collection("tables").document(t.id)
            batch.set(tRef, t, SetOptions.merge())
        }

        // 3. Demo Menu Categories
        val menuCategories = listOf(
            Category("MC1", "Chai", "Hot traditional teas", "MENU", true, 1),
            Category("MC2", "Coffee", "Hot & cold coffee brews", "MENU", true, 2),
            Category("MC3", "Snacks", "Breads, sandwiches & bites", "MENU", true, 3),
            Category("MC4", "Mocktails", "Refreshing coolers", "MENU", true, 4),
            Category("MC5", "Combos", "Value combo meals", "MENU", true, 5)
        )
        for (cat in menuCategories) {
            val catRef = db.collection("categories").document(cat.categoryId)
            batch.set(catRef, cat, SetOptions.merge())
        }

        // 4. Demo Inventory Categories
        val inventoryCategories = listOf(
            Category("IC1", "Dairy", "Milk, butter, paneer", "INVENTORY", true, 1),
            Category("IC2", "Spices & Tea", "Tea leaves, cardamom, masala", "INVENTORY", true, 2),
            Category("IC3", "Bakery & Breads", "Pav, sandwich bread, buns", "INVENTORY", true, 3),
            Category("IC4", "Packaging & Consumables", "Kulhads, cups, tissues", "INVENTORY", true, 4)
        )
        for (cat in inventoryCategories) {
            val catRef = db.collection("categories").document(cat.categoryId)
            batch.set(catRef, cat, SetOptions.merge())
        }

        // 5. Demo Suppliers
        val suppliers = listOf(
            Supplier("S1", "Gujarat Dairy Farm", "Ramesh Bhai", "+91 98250 12345", "", "", "14, Dairy Road", "Ahmedabad", "Gujarat", "380001", "24AAAAA1111A1Z1", "Primary milk supplier", true),
            Supplier("S2", "Apex Tea & Spices Emporium", "Kirit Shah", "+91 98240 54321", "", "", "8, Spice Market", "Ahmedabad", "Gujarat", "380002", "24AAAAA2222A1Z2", "Tea leaves & spices", true),
            Supplier("S3", "City Bakery & Packaging", "Imran Khan", "+91 98790 11223", "", "", "22, Industrial Area", "Ahmedabad", "Gujarat", "380003", "24AAAAA3333A1Z3", "Pav, buns & kulhads", true)
        )
        for (sup in suppliers) {
            val supRef = db.collection("suppliers").document(sup.supplierId)
            batch.set(supRef, sup, SetOptions.merge())
        }

        // 6. Demo Inventory Items
        val inventoryItems = listOf(
            InventoryItem("INV1", "Milk", "Fresh cow milk", "IC1", "Dairy", "INGREDIENT", "ml", "Litre", 1000L, 20000L, 5000L, 20000L, 6000L, true, "Standard milk stock"),
            InventoryItem("INV2", "Tea Powder", "Assam CTC tea leaves", "IC2", "Spices & Tea", "INGREDIENT", "grams", "Kg", 1000L, 5000L, 1000L, 5000L, 40000L, true, "Premium chai patti"),
            InventoryItem("INV3", "Sugar", "Crystal white sugar", "IC2", "Spices & Tea", "INGREDIENT", "grams", "Kg", 1000L, 10000L, 2000L, 10000L, 4500L, true, "Sweetener"),
            InventoryItem("INV4", "Bun Maska / Bread", "Fresh bakery bread & buns", "IC3", "Bakery & Breads", "RESALE_PRODUCT", "pieces", "Packet", 10L, 150L, 30L, 150L, 3000L, true, "For bun maska & sandwiches"),
            InventoryItem("INV5", "Kulhad / Paper Cup", "Traditional clay kulhad cups", "IC4", "Packaging & Consumables", "PACKAGING", "pieces", "Box", 50L, 500L, 100L, 500L, 10000L, true, "Chai serving cups")
        )
        for (inv in inventoryItems) {
            val invRef = db.collection("inventory_items").document(inv.inventoryItemId)
            batch.set(invRef, inv, SetOptions.merge())
        }

        // 7. Demo Menu Items
        val demoItems = listOf(
            MenuItem("M1", "Kulhad Masala Chai", "Chai", 4000L, "GST", 5, isVeg = true, inStock = true, sortOrder = 1),
            MenuItem("M2", "Ginger Tea", "Chai", 3000L, "GST", 5, isVeg = true, inStock = true, sortOrder = 2),
            MenuItem("M3", "Cold Coffee", "Coffee", 9000L, "GST", 5, isVeg = true, inStock = true, sortOrder = 3),
            MenuItem("M4", "Cappuccino", "Coffee", 11000L, "GST", 5, isVeg = true, inStock = true, sortOrder = 4),
            MenuItem("M5", "Bun Maska", "Snacks", 5000L, "GST", 5, isVeg = true, inStock = true, sortOrder = 5),
            MenuItem("M6", "Samosa Pav", "Snacks", 4000L, "GST", 5, isVeg = true, inStock = true, sortOrder = 6),
            MenuItem("M7", "Cheese Grill Sandwich", "Snacks", 12000L, "GST", 5, isVeg = true, inStock = true, sortOrder = 7),
            MenuItem("M8", "Paneer Wrap", "Snacks", 14000L, "GST", 5, isVeg = true, inStock = true, sortOrder = 8),
            MenuItem("M9", "Virgin Mojito", "Mocktails", 10000L, "GST", 5, isVeg = true, inStock = true, sortOrder = 9),
            MenuItem("M10", "Blue Lagoon", "Mocktails", 11000L, "GST", 5, isVeg = true, inStock = true, sortOrder = 10),
            MenuItem("M11", "Chai + Bun Maska Combo", "Combos", 8000L, "GST", 5, isVeg = true, inStock = true, sortOrder = 11),
            MenuItem("M12", "Coffee + Sandwich Combo", "Combos", 20000L, "GST", 5, isVeg = true, inStock = true, sortOrder = 12)
        )
        for (m in demoItems) {
            val mRef = db.collection("menu_items").document(m.id)
            batch.set(mRef, m, SetOptions.merge())
        }

        // 8. Demo Recipes
        val demoRecipes = listOf(
            Recipe(
                recipeId = "R1",
                menuItemId = "M1",
                menuItemNameSnapshot = "Kulhad Masala Chai",
                recipeName = "Kulhad Masala Chai Recipe",
                description = "Standard recipe for Chai Bathak special masala chai",
                ingredients = listOf(
                    RecipeIngredient("INV1", "Milk", 120L, "ml"),
                    RecipeIngredient("INV2", "Tea Powder", 10L, "grams"),
                    RecipeIngredient("INV3", "Sugar", 10L, "grams"),
                    RecipeIngredient("INV5", "Kulhad / Paper Cup", 1L, "pieces")
                ),
                isActive = true,
                version = 1
            ),
            Recipe(
                recipeId = "R2",
                menuItemId = "M2",
                menuItemNameSnapshot = "Ginger Tea",
                recipeName = "Ginger Tea Recipe",
                description = "Standard recipe for fresh ginger tea",
                ingredients = listOf(
                    RecipeIngredient("INV1", "Milk", 100L, "ml"),
                    RecipeIngredient("INV2", "Tea Powder", 8L, "grams"),
                    RecipeIngredient("INV3", "Sugar", 8L, "grams"),
                    RecipeIngredient("INV5", "Kulhad / Paper Cup", 1L, "pieces")
                ),
                isActive = true,
                version = 1
            )
        )
        for (recipe in demoRecipes) {
            val rRef = db.collection("recipes").document(recipe.recipeId)
            batch.set(rRef, recipe, SetOptions.merge())
        }

        batch.commit().await()
    }

    // ------------------------------------------------------------------
    // Admin & Management Operations
    // ------------------------------------------------------------------

    suspend fun addMenuItem(item: MenuItem): String {
        val docRef = if (item.id.isNotBlank()) {
            db.collection("menu_items").document(item.id)
        } else {
            db.collection("menu_items").document()
        }
        val newItem = item.copy(id = docRef.id)
        docRef.set(newItem).await()
        return docRef.id
    }

    suspend fun updateMenuItem(item: MenuItem) {
        require(item.id.isNotBlank()) { "Menu item ID cannot be blank for update" }
        val docRef = db.collection("menu_items").document(item.id)
        docRef.set(item, SetOptions.merge()).await()
    }

    suspend fun updateMenuItemStock(itemId: String, inStock: Boolean) {
        require(itemId.isNotBlank()) { "Menu item ID cannot be blank" }
        val docRef = db.collection("menu_items").document(itemId)
        docRef.update("inStock", inStock).await()
    }

    suspend fun addTable(table: TableModel): String {
        val docRef = if (table.id.isNotBlank()) {
            db.collection("tables").document(table.id)
        } else {
            db.collection("tables").document()
        }
        val newTable = table.copy(
            id = docRef.id,
            status = "AVAILABLE",
            activeOrderId = "",
            activeTotalPaise = 0L,
            openedAt = null
        )
        docRef.set(newTable).await()
        return docRef.id
    }

    suspend fun updateTable(table: TableModel) {
        require(table.id.isNotBlank()) { "Table ID cannot be blank for update" }
        val docRef = db.collection("tables").document(table.id)
        val updates = mapOf(
            "label" to table.label,
            "zone" to table.zone,
            "capacity" to table.capacity
        )
        docRef.update(updates).await()
    }

    suspend fun deleteTable(tableId: String) {
        require(tableId.isNotBlank()) { "Table ID cannot be blank for deletion" }
        val docRef = db.collection("tables").document(tableId)
        val snapshot = docRef.get().await()
        val table = snapshot.toObject(TableModel::class.java)

        if (table != null) {
            if (table.status != "AVAILABLE" || table.activeOrderId.isNotBlank()) {
                throw IllegalStateException("Cannot delete table '${table.label}' while it is OCCUPIED, BILLED, or has an active order.")
            }
        }
        docRef.delete().await()
    }

    suspend fun updateOutletConfig(config: OutletConfig) {
        val docRef = db.collection("outlet_config").document("default")
        val updated = config.copy(id = "default")
        docRef.set(updated, SetOptions.merge()).await()
    }

    // --- Restored Phase 7 & 8 Methods ---

    fun observeMenuCategories(): Flow<List<Category>> = callbackFlow {
        val listener = db.collection("categories")
            .whereEqualTo("categoryType", "MENU")
            .addSnapshotListener { snapshot, e ->
                if (e != null) { close(e); return@addSnapshotListener }
                val categories = snapshot?.toObjects(Category::class.java)?.sortedBy { it.sortOrder } ?: emptyList()
                trySend(categories)
            }
        awaitClose { listener.remove() }
    }

    fun observeInventoryCategories(): Flow<List<Category>> = callbackFlow {
        val listener = db.collection("categories")
            .whereEqualTo("categoryType", "INVENTORY")
            .addSnapshotListener { snapshot, e ->
                if (e != null) { close(e); return@addSnapshotListener }
                val categories = snapshot?.toObjects(Category::class.java)?.sortedBy { it.sortOrder } ?: emptyList()
                trySend(categories)
            }
        awaitClose { listener.remove() }
    }

    suspend fun addCategory(category: Category): String {
        val docRef = db.collection("categories").document()
        docRef.set(category.copy(categoryId = docRef.id)).await()
        return docRef.id
    }

    suspend fun updateCategory(category: Category) {
        db.collection("categories").document(category.categoryId).set(category).await()
    }

    suspend fun deleteCategorySafely(categoryId: String) {
        db.collection("categories").document(categoryId).delete().await()
    }

    suspend fun setCategoryActive(categoryId: String, isActive: Boolean) {
        db.collection("categories").document(categoryId).update("isActive", isActive).await()
    }

    suspend fun migrateExistingMenuCategories() {
        val menuSnapshot = db.collection("menu_items").get().await()
        val menuItems = menuSnapshot.toObjects(MenuItem::class.java)

        val uniqueCategoryNames = menuItems.map { it.category }
            .filter { it.isNotBlank() }
            .distinct()

        if (uniqueCategoryNames.isEmpty()) return

        val existingCategoriesSnapshot = db.collection("categories")
            .whereEqualTo("categoryType", "MENU")
            .get()
            .await()
        val existingNames = existingCategoriesSnapshot.toObjects(Category::class.java)
            .map { it.name.lowercase() }
            .toSet()

        val batch = db.batch()
        var sortOrder = existingNames.size + 1
        var addedCount = 0

        for (catName in uniqueCategoryNames) {
            if (!existingNames.contains(catName.lowercase())) {
                val catId = "cat_migrated_" + catName.lowercase().replace(Regex("[^a-z0-9]"), "_")
                val catRef = db.collection("categories").document(catId)
                val category = Category(
                    categoryId = catId,
                    name = catName,
                    description = "Migrated from existing menu items",
                    categoryType = "MENU",
                    isActive = true,
                    sortOrder = sortOrder++
                )
                batch.set(catRef, category, SetOptions.merge())
                addedCount++
            }
        }

        if (addedCount > 0) {
            batch.commit().await()
        }
    }

    fun observeInventoryItems(): Flow<List<InventoryItem>> = callbackFlow {
        val listener = db.collection("inventory_items")
            .addSnapshotListener { snapshot, e ->
                if (e != null) { close(e); return@addSnapshotListener }
                trySend(snapshot?.toObjects(InventoryItem::class.java) ?: emptyList())
            }
        awaitClose { listener.remove() }
    }

    suspend fun updateInventoryItem(item: InventoryItem) {
        val docId = if (item.inventoryItemId.isEmpty()) db.collection("inventory_items").document().id else item.inventoryItemId
        db.collection("inventory_items").document(docId).set(item.copy(inventoryItemId = docId)).await()
    }

    suspend fun addInventoryItem(item: InventoryItem): String {
        val docRef = db.collection("inventory_items").document()
        docRef.set(item.copy(inventoryItemId = docRef.id)).await()
        return docRef.id
    }

    suspend fun setInventoryItemActive(itemId: String, isActive: Boolean) {
        db.collection("inventory_items").document(itemId).update("isActive", isActive).await()
    }

    // --- Phase 9: Supplier Management ---

    fun observeSuppliers(): Flow<List<Supplier>> = callbackFlow {
        val listener = db.collection("suppliers")
            .orderBy("name", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, e ->
                if (e != null) { close(e); return@addSnapshotListener }
                if (snapshot != null) {
                    trySend(snapshot.toObjects(Supplier::class.java))
                } else {
                    trySend(emptyList())
                }
            }
        awaitClose { listener.remove() }
    }

    fun observeActiveSuppliers(): Flow<List<Supplier>> = callbackFlow {
        val listener = db.collection("suppliers")
            .addSnapshotListener { snapshot, e ->
                if (e != null) { close(e); return@addSnapshotListener }
                if (snapshot != null) {
                    val suppliers = snapshot.toObjects(Supplier::class.java)
                        .filter { it.isActive != false }
                        .sortedBy { it.name }
                    trySend(suppliers)
                } else {
                    trySend(emptyList())
                }
            }
        awaitClose { listener.remove() }
    }

    fun observeSupplier(supplierId: String): Flow<Supplier?> = callbackFlow {
        val listener = if (supplierId.isBlank()) {
            trySend(null)
            null
        } else {
            db.collection("suppliers").document(supplierId)
                .addSnapshotListener { snapshot, e ->
                    if (e != null) { close(e); return@addSnapshotListener }
                    if (snapshot != null && snapshot.exists()) {
                        trySend(snapshot.toObject(Supplier::class.java))
                    } else {
                        trySend(null)
                    }
                }
        }
        awaitClose { listener?.remove() }
    }

    suspend fun addSupplier(supplier: Supplier): String {
        val nameTrimmed = supplier.name.trim()
        if (nameTrimmed.isEmpty()) {
            throw IllegalArgumentException("Supplier name is required")
        }

        val existing = db.collection("suppliers")
            .whereEqualTo("isActive", true)
            .get()
            .await()
            .toObjects(Supplier::class.java)
        
        if (existing.any { it.name.trim().equals(nameTrimmed, ignoreCase = true) }) {
            throw IllegalArgumentException("An active supplier with this name already exists")
        }

        val docRef = db.collection("suppliers").document()
        val cleanSupplier = supplier.copy(
            supplierId = docRef.id,
            name = nameTrimmed,
            contactPerson = supplier.contactPerson.trim(),
            phone = supplier.phone.trim(),
            alternatePhone = supplier.alternatePhone.trim(),
            email = supplier.email.trim(),
            address = supplier.address.trim(),
            city = supplier.city.trim(),
            state = supplier.state.trim(),
            pincode = supplier.pincode.trim(),
            gstin = supplier.gstin.trim(),
            notes = supplier.notes.trim(),
            updatedAt = Timestamp.now()
        )

        docRef.set(cleanSupplier).await()
        return docRef.id
    }

    suspend fun updateSupplier(supplier: Supplier) {
        val nameTrimmed = supplier.name.trim()
        if (nameTrimmed.isEmpty()) {
            throw IllegalArgumentException("Supplier name is required")
        }

        if (supplier.isActive) {
            val existing = db.collection("suppliers")
                .whereEqualTo("isActive", true)
                .get()
                .await()
                .toObjects(Supplier::class.java)

            if (existing.any { it.supplierId != supplier.supplierId && it.name.trim().equals(nameTrimmed, ignoreCase = true) }) {
                throw IllegalArgumentException("An active supplier with this name already exists")
            }
        }

        val cleanSupplier = supplier.copy(
            name = nameTrimmed,
            contactPerson = supplier.contactPerson.trim(),
            phone = supplier.phone.trim(),
            alternatePhone = supplier.alternatePhone.trim(),
            email = supplier.email.trim(),
            address = supplier.address.trim(),
            city = supplier.city.trim(),
            state = supplier.state.trim(),
            pincode = supplier.pincode.trim(),
            gstin = supplier.gstin.trim(),
            notes = supplier.notes.trim(),
            updatedAt = Timestamp.now()
        )
        
        db.collection("suppliers").document(supplier.supplierId).set(cleanSupplier).await()
    }

    suspend fun setSupplierActive(supplierId: String, isActive: Boolean) {
        db.collection("suppliers").document(supplierId)
            .update(
                "isActive", isActive,
                "updatedAt", Timestamp.now()
            ).await()
    }

    suspend fun searchSuppliers(query: String): List<Supplier> {
        val cleanQuery = query.trim().lowercase()
        if (cleanQuery.isEmpty()) return emptyList()

        return db.collection("suppliers")
            .get()
            .await()
            .toObjects(Supplier::class.java)
            .filter { supplier ->
                supplier.name.lowercase().contains(cleanQuery) ||
                supplier.contactPerson.lowercase().contains(cleanQuery) ||
                supplier.phone.contains(cleanQuery) ||
                supplier.gstin.lowercase().contains(cleanQuery)
            }
    }

    // --- Stock Movements ---

    suspend fun addStockMovement(movement: com.pinankh.chaibethakbar.model.StockMovement): String {
        val movementId = if (movement.movementId.isEmpty()) {
            db.collection("stock_movements").document().id
        } else {
            movement.movementId
        }

        val ref = db.collection("stock_movements").document(movementId)
        val m = movement.copy(
            movementId = movementId,
            operationTimestamp = Timestamp.now()
        )

        db.runTransaction { transaction ->
            val existing = transaction.get(ref)
            if (!existing.exists()) {
                transaction.set(ref, m)
            }
            null
        }.await()
        return movementId
    }

    fun observeStockMovements(): Flow<List<com.pinankh.chaibethakbar.model.StockMovement>> = callbackFlow {
        val listener = db.collection("stock_movements")
            .orderBy("operationTimestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val moves = snapshot?.toObjects(com.pinankh.chaibethakbar.model.StockMovement::class.java) ?: emptyList()
                trySend(moves)
            }
        awaitClose { listener.remove() }
    }

    // --- Supplier Payments ---

    suspend fun addSupplierPayment(payment: com.pinankh.chaibethakbar.model.SupplierPayment): String {
        // Payment ID is generated BEFORE submission for idempotency and tracking
        val paymentId = if (payment.paymentId.isEmpty()) {
            db.collection("supplier_payments").document().id
        } else {
            payment.paymentId
        }

        val paymentRef = db.collection("supplier_payments").document(paymentId)
        val m = payment.copy(paymentId = paymentId)

        if (m.purchaseId.isNotEmpty()) {
            val purchaseRef = db.collection("purchases").document(m.purchaseId)

            // Using Firestore Transaction for atomicity instead of Batch.
            // A transaction ensures a read-modify-write loop, preventing concurrent overpayments.
            db.runTransaction { transaction ->
                val purchaseSnap = transaction.get(purchaseRef)
                val purchase = purchaseSnap.toObject(com.pinankh.chaibethakbar.model.Purchase::class.java)
                
                if (purchase != null) {
                    if (purchase.status != "POSTED") {
                        throw com.google.firebase.firestore.FirebaseFirestoreException(
                            "Cannot pay against a cancelled or draft purchase.",
                            com.google.firebase.firestore.FirebaseFirestoreException.Code.ABORTED
                        )
                    }

                    if (m.amountPaise > purchase.outstandingAmountPaise) {
                        throw com.google.firebase.firestore.FirebaseFirestoreException(
                            "Payment amount exceeds the outstanding balance.",
                            com.google.firebase.firestore.FirebaseFirestoreException.Code.ABORTED
                        )
                    }

                    val newPaid = purchase.paidAmountPaise + m.amountPaise
                    val newOutstanding = purchase.totalPaise - newPaid

                    transaction.update(
                        purchaseRef,
                        "paidAmountPaise", newPaid,
                        "outstandingAmountPaise", newOutstanding,
                        "updatedAt", Timestamp.now()
                    )
                }

                // Check if payment already exists to ensure idempotency within the transaction
                val existingPayment = transaction.get(paymentRef)
                if (!existingPayment.exists()) {
                    transaction.set(paymentRef, m)
                }
                
                null // Transaction completes successfully
            }.await()
        } else {
            // Unallocated Advance Payment (no purchase ID attached)
            // Can be processed as a standard batch since no concurrent purchase balance needs read-modify-write.
            val batch = db.batch()
            batch.set(paymentRef, m)
            batch.commit().await()
        }

        return paymentId
    }

    fun observeSupplierPayments(supplierId: String): Flow<List<com.pinankh.chaibethakbar.model.SupplierPayment>> = callbackFlow {
        val listener = if (supplierId.isBlank()) {
            trySend(emptyList())
            null
        } else {
            db.collection("supplier_payments")
                .whereEqualTo("supplierId", supplierId)
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val payments = snapshot?.toObjects(com.pinankh.chaibethakbar.model.SupplierPayment::class.java) ?: emptyList()
                    trySend(payments)
                }
        }
        awaitClose { listener?.remove() }
    }
    
    fun observePurchasesForSupplier(supplierId: String): Flow<List<com.pinankh.chaibethakbar.model.Purchase>> = callbackFlow {
        val listener = if (supplierId.isBlank()) {
            trySend(emptyList())
            null
        } else {
            db.collection("purchases")
                .whereEqualTo("supplierId", supplierId)
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val purchases = snapshot?.toObjects(com.pinankh.chaibethakbar.model.Purchase::class.java) ?: emptyList()
                    trySend(purchases)
                }
        }
        awaitClose { listener?.remove() }
    }

    fun observeAllStockMovements(): Flow<List<com.pinankh.chaibethakbar.model.StockMovement>> = callbackFlow {
        val listener = db.collection("stock_movements")
            .orderBy("operationTimestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val moves = snapshot?.toObjects(com.pinankh.chaibethakbar.model.StockMovement::class.java) ?: emptyList()
                trySend(moves)
            }
        awaitClose { listener.remove() }
    }

    fun observeAllSupplierPayments(): Flow<List<com.pinankh.chaibethakbar.model.SupplierPayment>> = callbackFlow {
        val listener = db.collection("supplier_payments")
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val payments = snapshot?.toObjects(com.pinankh.chaibethakbar.model.SupplierPayment::class.java) ?: emptyList()
                trySend(payments)
            }
        awaitClose { listener.remove() }
    }

    fun observeAllOrders(): Flow<List<com.pinankh.chaibethakbar.model.PosOrder>> = callbackFlow {
        val listener = db.collection("orders")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val orders = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(com.pinankh.chaibethakbar.model.PosOrder::class.java)
                }?.sortedByDescending { (it.closedAt ?: it.createdAt)?.seconds ?: Long.MAX_VALUE } ?: emptyList()
                trySend(orders)
            }
        awaitClose { listener.remove() }
    }
}

