package com.pinankh.chaibethakbar.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.pinankh.chaibethakbar.model.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class CorporateRepository private constructor(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    companion object {
        @Volatile
        private var instance: CorporateRepository? = null

        fun getInstance(): CorporateRepository {
            return instance ?: synchronized(this) {
                instance ?: CorporateRepository().also { instance = it }
            }
        }
    }

    private val customersCollection = db.collection("corporate_customers")
    private val deliveriesCollection = db.collection("corporate_deliveries")
    private val invoicesCollection = db.collection("corporate_invoices")
    private val ledgerCollection = db.collection("corporate_ledger")
    private val paymentsCollection = db.collection("corporate_payments")
    private val schedulesCollection = db.collection("corporate_schedules")
    private val menuItemsCollection = db.collection("menu_items")

    private fun DocumentSnapshot.toCorporateCustomer(): CorporateCustomer? {
        if (!exists()) return null
        val customer = toObject(CorporateCustomer::class.java) ?: return null
        val activeBool = if (contains("active")) getBoolean("active") else null
        return if (activeBool != null) customer.copy(isActive = activeBool) else customer
    }

    fun observeCorporateCustomers(): Flow<List<CorporateCustomer>> = callbackFlow {
        val listener = customersCollection
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { it.toCorporateCustomer() } ?: emptyList()
                trySend(list.sortedBy { it.companyName })
            }
        awaitClose { listener.remove() }
    }

    fun observeActiveCorporateCustomers(): Flow<List<CorporateCustomer>> = callbackFlow {
        val listener = customersCollection
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { it.toCorporateCustomer() } ?: emptyList()
                trySend(list.filter { it.isActive }.sortedBy { it.companyName })
            }
        awaitClose { listener.remove() }
    }

    fun observeCorporateCustomer(customerId: String): Flow<CorporateCustomer?> = callbackFlow {
        val listener = if (customerId.isBlank()) {
            trySend(null)
            null
        } else {
            customersCollection.document(customerId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null || !snapshot.exists()) {
                        trySend(null)
                        return@addSnapshotListener
                    }
                    trySend(snapshot.toCorporateCustomer())
                }
        }
        awaitClose { listener?.remove() }
    }

    fun observeCorporateDeliveries(customerId: String): Flow<List<CorporateDelivery>> = callbackFlow {
        val listener = if (customerId.isBlank()) {
            trySend(emptyList())
            null
        } else {
            deliveriesCollection
                .whereEqualTo("customerId", customerId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snapshot?.toObjects(CorporateDelivery::class.java) ?: emptyList()
                    trySend(list.sortedByDescending { it.deliveryDate })
                }
        }
        awaitClose { listener?.remove() }
    }

    fun observeCorporateInvoices(customerId: String): Flow<List<CorporateInvoice>> = callbackFlow {
        val listener = if (customerId.isBlank()) {
            trySend(emptyList())
            null
        } else {
            invoicesCollection
                .whereEqualTo("customerId", customerId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snapshot?.toObjects(CorporateInvoice::class.java) ?: emptyList()
                    trySend(list.sortedByDescending { it.billingMonth })
                }
        }
        awaitClose { listener?.remove() }
    }

    fun observeCorporateLedger(customerId: String): Flow<List<CorporateLedgerEntry>> = callbackFlow {
        val listener = if (customerId.isBlank()) {
            trySend(emptyList())
            null
        } else {
            ledgerCollection
                .whereEqualTo("customerId", customerId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snapshot?.toObjects(CorporateLedgerEntry::class.java) ?: emptyList()
                    trySend(list.sortedByDescending { it.entryDate })
                }
        }
        awaitClose { listener?.remove() }
    }

    fun observeCorporatePayments(customerId: String): Flow<List<CorporatePayment>> = callbackFlow {
        val listener = if (customerId.isBlank()) {
            trySend(emptyList())
            null
        } else {
            paymentsCollection
                .whereEqualTo("customerId", customerId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snapshot?.toObjects(CorporatePayment::class.java) ?: emptyList()
                    trySend(list.sortedByDescending { it.paymentDate })
                }
        }
        awaitClose { listener?.remove() }
    }

    fun observeCorporateSchedules(customerId: String): Flow<List<CorporateSchedule>> = callbackFlow {
        val listener = if (customerId.isBlank()) {
            trySend(emptyList())
            null
        } else {
            schedulesCollection
                .whereEqualTo("customerId", customerId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snapshot?.toObjects(CorporateSchedule::class.java) ?: emptyList()
                    trySend(list.sortedBy { it.scheduleName })
                }
        }
        awaitClose { listener?.remove() }
    }

    fun observeCorporateSchedule(scheduleId: String): Flow<CorporateSchedule?> = callbackFlow {
        val listener = if (scheduleId.isBlank()) {
            trySend(null)
            null
        } else {
            schedulesCollection.document(scheduleId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null || !snapshot.exists()) {
                        trySend(null)
                        return@addSnapshotListener
                    }
                    trySend(snapshot.toObject(CorporateSchedule::class.java))
                }
        }
        awaitClose { listener?.remove() }
    }

    suspend fun addCorporateCustomer(customer: CorporateCustomer): String {
        validateCustomer(customer)

        val trimmedName = customer.companyName.trim()
        val existingSnapshot = customersCollection.get().await()
        val existingCustomers = existingSnapshot.documents.mapNotNull { it.toCorporateCustomer() }
        if (existingCustomers.any { it.isActive && it.companyName.trim().equals(trimmedName, ignoreCase = true) }) {
            throw IllegalArgumentException("An active corporate company with this name already exists.")
        }

        val docRef = customersCollection.document()
        val cleanCustomer = customer.copy(
            customerId = docRef.id,
            companyName = trimmedName,
            contactPerson = customer.contactPerson.trim(),
            phone = customer.phone.trim(),
            email = customer.email.trim().lowercase(),
            billingAddress = customer.billingAddress.trim(),
            deliveryAddress = customer.deliveryAddress.trim(),
            gstin = customer.gstin.trim().uppercase(),
            notes = customer.notes.trim()
        )
        docRef.set(cleanCustomer).await()
        return docRef.id
    }

    suspend fun updateCorporateCustomer(customer: CorporateCustomer) {
        if (customer.customerId.isBlank()) {
            throw IllegalArgumentException("Customer ID is required for update")
        }
        validateCustomer(customer)

        val trimmedName = customer.companyName.trim()
        val existingSnapshot = customersCollection.get().await()
        val existingCustomers = existingSnapshot.documents.mapNotNull { it.toCorporateCustomer() }
        if (existingCustomers.any { it.customerId != customer.customerId && it.isActive && it.companyName.trim().equals(trimmedName, ignoreCase = true) }) {
            throw IllegalArgumentException("An active corporate company with this name already exists.")
        }

        val cleanCustomer = customer.copy(
            companyName = trimmedName,
            contactPerson = customer.contactPerson.trim(),
            phone = customer.phone.trim(),
            email = customer.email.trim().lowercase(),
            billingAddress = customer.billingAddress.trim(),
            deliveryAddress = customer.deliveryAddress.trim(),
            gstin = customer.gstin.trim().uppercase(),
            notes = customer.notes.trim()
        )
        customersCollection.document(customer.customerId).set(cleanCustomer).await()
    }

    suspend fun setCorporateCustomerActive(customerId: String, isActive: Boolean) {
        if (customerId.isBlank()) return
        customersCollection.document(customerId).update("active", isActive).await()
    }

    suspend fun addCorporateSchedule(schedule: CorporateSchedule): String {
        validateSchedule(schedule)
        val docRef = schedulesCollection.document()
        val cleanSchedule = schedule.copy(
            scheduleId = docRef.id,
            scheduleName = schedule.scheduleName.trim()
        )
        docRef.set(cleanSchedule).await()
        return docRef.id
    }

    suspend fun updateCorporateSchedule(schedule: CorporateSchedule) {
        if (schedule.scheduleId.isBlank()) {
            throw IllegalArgumentException("Schedule ID is required for update.")
        }
        validateSchedule(schedule)
        val cleanSchedule = schedule.copy(
            scheduleName = schedule.scheduleName.trim()
        )
        schedulesCollection.document(schedule.scheduleId).set(cleanSchedule).await()
    }

    suspend fun setScheduleActive(scheduleId: String, isActive: Boolean) {
        if (scheduleId.isBlank()) return
        schedulesCollection.document(scheduleId).update("active", isActive).await()
    }

    suspend fun addCorporateDelivery(delivery: CorporateDelivery): String {
        validateDelivery(delivery)
        val docRef = deliveriesCollection.document()

        val calculatedItems = delivery.items.map { item ->
            val lineTotal = item.deliveredQty * item.unitPricePaise
            item.copy(totalPaise = lineTotal)
        }
        val subtotal = calculatedItems.sumOf { it.totalPaise }

        val occurrence = if (delivery.occurrenceId.isNotBlank()) {
            delivery.occurrenceId
        } else if (delivery.scheduleId.isNotBlank() && delivery.deliveryDate.isNotBlank() && delivery.slotId.isNotBlank()) {
            "${delivery.scheduleId}_${delivery.deliveryDate}_${delivery.slotId}"
        } else {
            java.util.UUID.randomUUID().toString()
        }

        val cleanDelivery = delivery.copy(
            deliveryId = docRef.id,
            occurrenceId = occurrence,
            items = calculatedItems,
            subtotalPaise = subtotal,
            totalPaise = subtotal,
            status = "DRAFT",
            inventoryDeducted = false
        )
        docRef.set(cleanDelivery).await()
        return docRef.id
    }

    suspend fun updateCorporateDelivery(delivery: CorporateDelivery) {
        if (delivery.deliveryId.isBlank()) {
            throw IllegalArgumentException("Delivery ID is required for update.")
        }
        val existingDoc = deliveriesCollection.document(delivery.deliveryId).get().await()
        val existing = existingDoc.toObject(CorporateDelivery::class.java)
        if (existing != null && existing.status == "CONFIRMED") {
            throw IllegalStateException("Cannot edit a confirmed delivery.")
        }

        validateDelivery(delivery)
        val calculatedItems = delivery.items.map { item ->
            val lineTotal = item.deliveredQty * item.unitPricePaise
            item.copy(totalPaise = lineTotal)
        }
        val subtotal = calculatedItems.sumOf { it.totalPaise }

        val cleanDelivery = delivery.copy(
            items = calculatedItems,
            subtotalPaise = subtotal,
            totalPaise = subtotal
        )
        deliveriesCollection.document(delivery.deliveryId).set(cleanDelivery).await()
    }

    suspend fun confirmCorporateDelivery(deliveryId: String) {
        if (deliveryId.isBlank()) throw IllegalArgumentException("Delivery ID is required.")

        val deliveryDoc = deliveriesCollection.document(deliveryId).get().await()
        val delivery = deliveryDoc.toObject(CorporateDelivery::class.java)
            ?: throw IllegalStateException("Delivery not found.")

        if (delivery.status == "CONFIRMED" || delivery.inventoryDeducted) return

        if (delivery.items.none { it.deliveredQty > 0 }) {
            throw IllegalArgumentException("At least one positive delivered quantity is required for confirmation.")
        }

        // Fetch active recipes
        val recipesSnapshot = db.collection("recipes").get().await()
        val recipesMap = recipesSnapshot.toObjects(Recipe::class.java).associateBy { it.menuItemId }

        // Aggregate ingredient consumption
        val ingredientConsumption = mutableMapOf<String, Long>()
        val recipeContributionsMap = mutableMapOf<String, MutableList<RecipeContribution>>()

        for (item in delivery.items) {
            if (item.deliveredQty <= 0) continue
            val recipe = recipesMap[item.menuItemId]
            if (recipe != null && recipe.isActive) {
                for (ing in recipe.ingredients) {
                    val consumed = ing.quantityBaseUnits * item.deliveredQty
                    ingredientConsumption[ing.inventoryItemId] = (ingredientConsumption[ing.inventoryItemId] ?: 0L) + consumed

                    val contribution = RecipeContribution(
                        menuItemId = item.menuItemId,
                        menuItemName = item.menuItemNameSnapshot,
                        recipeId = recipe.recipeId,
                        recipeVersion = recipe.version,
                        orderedMenuQty = item.deliveredQty,
                        ingredientQtyPerUnit = ing.quantityBaseUnits,
                        totalContributionBaseUnits = consumed,
                        baseUnit = ing.baseUnitSnapshot
                    )
                    recipeContributionsMap.getOrPut(ing.inventoryItemId) { mutableListOf() }.add(contribution)
                }
            }
        }

        // Execute atomic transaction
        db.runTransaction { transaction ->
            val freshDeliveryDoc = transaction.get(deliveriesCollection.document(deliveryId))
            val freshDelivery = freshDeliveryDoc.toObject(CorporateDelivery::class.java)
                ?: throw IllegalStateException("Delivery not found.")

            if (freshDelivery.status == "CONFIRMED" || freshDelivery.inventoryDeducted) {
                return@runTransaction
            }

            // Deduct inventory and create stock movements
            for ((invId, consumedBaseUnits) in ingredientConsumption) {
                val invRef = db.collection("inventory_items").document(invId)
                val invSnap = transaction.get(invRef)
                val invItem = invSnap.toObject(InventoryItem::class.java)
                val currentStock = invItem?.currentStockBaseUnits ?: 0L
                val newStock = currentStock - consumedBaseUnits

                transaction.update(invRef, "currentStockBaseUnits", newStock)

                val movementId = "corpsaleout_${deliveryId}_$invId"
                val movementRef = db.collection("stock_movements").document(movementId)
                val movement = StockMovement(
                    movementId = movementId,
                    inventoryItemId = invId,
                    movementType = "SALE_OUT",
                    quantityBaseUnits = consumedBaseUnits,
                    itemSnapshotName = invItem?.name ?: "",
                    baseUnit = invItem?.baseUnit ?: "",
                    reason = "Corporate Delivery Confirmation (${freshDelivery.customerNameSnapshot})",
                    referenceNumber = freshDelivery.deliveryId,
                    orderId = freshDelivery.deliveryId,
                    contributions = recipeContributionsMap[invId] ?: emptyList()
                )
                transaction.set(movementRef, movement)
            }

            // Create financial ledger entry
            val entryId = "le_corp_${deliveryId}"
            val ledgerRef = db.collection("corporate_ledger").document(entryId)
            val ledgerEntry = CorporateLedgerEntry(
                entryId = entryId,
                customerId = freshDelivery.customerId,
                entryDate = freshDelivery.deliveryDate,
                entryType = "DEBIT_DELIVERY",
                referenceId = freshDelivery.deliveryId,
                referenceNumber = freshDelivery.deliveryId,
                debitPaise = freshDelivery.totalPaise,
                creditPaise = 0L,
                runningBalancePaise = freshDelivery.totalPaise,
                notes = "Corporate Delivery Confirmed (${freshDelivery.items.size} items)"
            )
            transaction.set(ledgerRef, ledgerEntry)

            // Update delivery status
            transaction.update(
                deliveriesCollection.document(deliveryId),
                mapOf(
                    "status" to "CONFIRMED",
                    "inventoryDeducted" to true,
                    "confirmedAt" to com.google.firebase.Timestamp.now()
                )
            )
        }.await()
    }

    suspend fun generateMonthlyInvoice(customerId: String, billingMonth: String): String {
        if (customerId.isBlank() || billingMonth.isBlank()) {
            throw IllegalArgumentException("Customer ID and billing month are required.")
        }
        val customerDoc = customersCollection.document(customerId).get().await()
        val customer = customerDoc.toCorporateCustomer()
            ?: throw IllegalArgumentException("Customer not found.")

        val ym = java.time.YearMonth.parse(billingMonth)
        val startDate = ym.atDay(1).toString()
        val endDate = ym.atEndOfMonth().toString()

        val existingInvSnap = invoicesCollection
            .whereEqualTo("customerId", customerId)
            .whereEqualTo("billingMonth", billingMonth)
            .get().await()

        if (!existingInvSnap.isEmpty) {
            val existing = existingInvSnap.documents.first().toObject(CorporateInvoice::class.java)
            if (existing != null && existing.status == "FINALIZED") {
                throw IllegalStateException("A finalized invoice already exists for billing month $billingMonth.")
            }
        }

        val deliveriesSnap = deliveriesCollection
            .whereEqualTo("customerId", customerId)
            .whereEqualTo("status", "CONFIRMED")
            .get().await()

        val periodDeliveries = deliveriesSnap.toObjects(CorporateDelivery::class.java)
            .filter { it.deliveryDate in startDate..endDate }

        val allInvoicesSnap = invoicesCollection
            .whereEqualTo("customerId", customerId)
            .whereEqualTo("status", "FINALIZED")
            .get().await()
        val finalizedInvoices = allInvoicesSnap.toObjects(CorporateInvoice::class.java)
        val alreadyBilledDeliveryIds = finalizedInvoices.flatMap { it.deliveryIds }.toSet()

        val eligibleDeliveries = periodDeliveries.filter { it.deliveryId !in alreadyBilledDeliveryIds }

        if (eligibleDeliveries.isEmpty()) {
            throw IllegalArgumentException("No unbilled confirmed deliveries found for billing month $billingMonth.")
        }

        val invoiceLines = mutableListOf<CorporateInvoiceLine>()
        var subtotal = 0L
        var totalTax = 0L

        for (del in eligibleDeliveries) {
            for (item in del.items) {
                if (item.deliveredQty <= 0) continue
                invoiceLines.add(
                    CorporateInvoiceLine(
                        deliveryId = del.deliveryId,
                        deliveryDate = del.deliveryDate,
                        menuItemId = item.menuItemId,
                        menuItemNameSnapshot = item.menuItemNameSnapshot,
                        qty = item.deliveredQty,
                        unitPricePaise = item.unitPricePaise,
                        totalPaise = item.totalPaise
                    )
                )
                subtotal += item.totalPaise
                totalTax += (item.cgstPaise + item.sgstPaise + item.vatPaise)
            }
        }

        val grandTotal = subtotal + totalTax
        val invoiceNo = "CBB-CORP-${billingMonth.replace("-", "")}-${customer.companyName.take(3).uppercase()}-${System.currentTimeMillis().toString().takeLast(4)}"
        val invoiceId = "inv_${customerId}_${billingMonth.replace("-", "")}"

        val invoice = CorporateInvoice(
            invoiceId = invoiceId,
            invoiceNo = invoiceNo,
            customerId = customerId,
            customerNameSnapshot = customer.companyName,
            billingMonth = billingMonth,
            startDate = startDate,
            endDate = endDate,
            deliveryIds = eligibleDeliveries.map { it.deliveryId },
            lines = invoiceLines,
            subtotalPaise = subtotal,
            taxPaise = totalTax,
            totalPaise = grandTotal,
            status = "DRAFT"
        )

        invoicesCollection.document(invoiceId).set(invoice).await()
        return invoiceId
    }

    suspend fun finalizeInvoice(invoiceId: String) {
        if (invoiceId.isBlank()) throw IllegalArgumentException("Invoice ID is required.")

        db.runTransaction { transaction ->
            val invoiceRef = invoicesCollection.document(invoiceId)
            val invSnap = transaction.get(invoiceRef)
            val invoice = invSnap.toObject(CorporateInvoice::class.java)
                ?: throw IllegalStateException("Invoice not found.")

            if (invoice.status == "FINALIZED") {
                return@runTransaction
            }
            if (invoice.status != "DRAFT") {
                throw IllegalStateException("Only DRAFT invoices can be finalized.")
            }

            transaction.update(
                invoiceRef,
                mapOf(
                    "status" to "FINALIZED",
                    "finalizedAt" to com.google.firebase.Timestamp.now()
                )
            )

            val entryId = "le_inv_${invoiceId}"
            val ledgerRef = ledgerCollection.document(entryId)
            val infoEntry = CorporateLedgerEntry(
                entryId = entryId,
                customerId = invoice.customerId,
                entryDate = java.time.LocalDate.now().toString(),
                entryType = "INFO_INVOICE",
                referenceId = invoice.invoiceId,
                referenceNumber = invoice.invoiceNo,
                debitPaise = 0L,
                creditPaise = 0L,
                runningBalancePaise = 0L,
                notes = "Monthly Invoice Finalized #${invoice.invoiceNo} (${invoice.billingMonth})"
            )
            transaction.set(ledgerRef, infoEntry)
        }.await()
    }

    suspend fun getActiveMenuItems(): List<MenuItem> {
        val snapshot = menuItemsCollection.get().await()
        return snapshot.toObjects(MenuItem::class.java).filter { it.inStock }
    }

    suspend fun searchCorporateCustomers(query: String): List<CorporateCustomer> {
        val cleanQuery = query.trim().lowercase()
        val snapshot = customersCollection.get().await()
        val list = snapshot.documents.mapNotNull { it.toCorporateCustomer() }
        if (cleanQuery.isBlank()) return list.sortedBy { it.companyName }
        return list.filter {
            it.companyName.lowercase().contains(cleanQuery) ||
                    it.contactPerson.lowercase().contains(cleanQuery) ||
                    it.phone.contains(cleanQuery) ||
                    it.email.lowercase().contains(cleanQuery) ||
                    it.deliveryAddress.lowercase().contains(cleanQuery)
        }.sortedBy { it.companyName }
    }

    suspend fun seedDemoCorporateCustomers() {
        val snapshot = customersCollection.get().await()
        if (!snapshot.isEmpty) return

        val demoCustomers = listOf(
            CorporateCustomer(
                customerId = "corp-1",
                companyName = "TechCorp Solutions Pvt Ltd",
                contactPerson = "Rahul Mehta",
                phone = "+91 98250 12345",
                email = "billing@techcorp.io",
                deliveryAddress = "101, Cyber Park, SG Highway, Ahmedabad",
                billingAddress = "101, Cyber Park, SG Highway, Ahmedabad",
                gstin = "24AAAAA0000A1Z5",
                creditLimitPaise = 500000L,
                billingDay = 1,
                paymentDueDays = 30,
                isActive = true,
                notes = "Morning and evening tea delivery for office staff."
            ),
            CorporateCustomer(
                customerId = "corp-2",
                companyName = "Apex Creative Studio",
                contactPerson = "Priya Sharma",
                phone = "+91 98240 54321",
                email = "accounts@apexstudio.design",
                deliveryAddress = "402, Titanium Heights, Bodakdev, Ahmedabad",
                billingAddress = "402, Titanium Heights, Bodakdev, Ahmedabad",
                gstin = "24BBBBB1111B2Z6",
                creditLimitPaise = 300000L,
                billingDay = 1,
                paymentDueDays = 15,
                isActive = true,
                notes = "Afternoon coffee and snacks."
            ),
            CorporateCustomer(
                customerId = "corp-3",
                companyName = "Greenwood International School",
                contactPerson = "Principal V. Patel",
                phone = "+91 98790 11223",
                email = "admin@greenwoodschool.edu",
                deliveryAddress = "Campus Road, Bopal, Ahmedabad",
                billingAddress = "Campus Road, Bopal, Ahmedabad",
                gstin = "24CCCCC2222C3Z7",
                creditLimitPaise = 1000000L,
                billingDay = 5,
                paymentDueDays = 30,
                isActive = true,
                notes = "Staff room tea supply twice daily."
            ),
            CorporateCustomer(
                customerId = "corp-4",
                companyName = "Sterling Legal Associates",
                contactPerson = "Adv. Hemant Shah",
                phone = "+91 94260 77889",
                email = "office@sterlinglegal.in",
                deliveryAddress = "12, High Court Chambers, Ashram Road, Ahmedabad",
                billingAddress = "12, High Court Chambers, Ashram Road, Ahmedabad",
                gstin = "24DDDDD3333D4Z8",
                creditLimitPaise = 200000L,
                billingDay = 1,
                paymentDueDays = 15,
                isActive = true,
                notes = "Client meeting refreshments."
            ),
            CorporateCustomer(
                customerId = "corp-5",
                companyName = "Nova Healthcare & Diagnostics",
                contactPerson = "Dr. Sneha Desai",
                phone = "+91 99090 44556",
                email = "finance@novahealth.org",
                deliveryAddress = "5th Floor, Health Hub, Navrangpura, Ahmedabad",
                billingAddress = "5th Floor, Health Hub, Navrangpura, Ahmedabad",
                gstin = "24EEEEE4444E5Z9",
                creditLimitPaise = 750000L,
                billingDay = 1,
                paymentDueDays = 30,
                isActive = true,
                notes = "24/7 staff support delivery."
            )
        )

        for (cust in demoCustomers) {
            customersCollection.document(cust.customerId).set(cust).await()
        }
    }

    private fun validateCustomer(customer: CorporateCustomer) {
        if (customer.companyName.isBlank()) {
            throw IllegalArgumentException("Company name is required.")
        }
        if (customer.deliveryAddress.isBlank()) {
            throw IllegalArgumentException("Delivery address is required.")
        }
        if (customer.phone.isNotBlank() && !customer.phone.matches(Regex("^[+]?[0-9\\s-]{8,15}$"))) {
            throw IllegalArgumentException("Invalid mobile/phone format.")
        }
        if (customer.email.isNotBlank() && !android.util.Patterns.EMAIL_ADDRESS.matcher(customer.email).matches()) {
            throw IllegalArgumentException("Invalid email format.")
        }
        if (customer.gstin.isNotBlank() && customer.gstin.length != 15) {
            throw IllegalArgumentException("GSTIN must be exactly 15 characters.")
        }
        if (customer.billingDay !in 1..31) {
            throw IllegalArgumentException("Billing day must be between 1 and 31.")
        }
        if (customer.paymentDueDays < 0) {
            throw IllegalArgumentException("Payment due days cannot be negative.")
        }
        if (customer.creditLimitPaise < 0L) {
            throw IllegalArgumentException("Credit limit cannot be negative.")
        }
    }

    private fun validateSchedule(schedule: CorporateSchedule) {
        if (schedule.scheduleName.isBlank()) {
            throw IllegalArgumentException("Schedule name cannot be blank.")
        }
        if (schedule.customerId.isBlank()) {
            throw IllegalArgumentException("Customer ID is required for schedule.")
        }
        if (schedule.selectedWeekdays.isEmpty()) {
            throw IllegalArgumentException("At least one weekday must be selected.")
        }
        if (schedule.slots.isEmpty()) {
            throw IllegalArgumentException("At least one delivery slot is required.")
        }
        val slotNames = mutableSetOf<String>()
        for (slot in schedule.slots) {
            if (slot.slotName.isBlank()) {
                throw IllegalArgumentException("Delivery slot name cannot be blank.")
            }
            if (!slotNames.add(slot.slotName.trim().lowercase())) {
                throw IllegalArgumentException("Duplicate delivery slot name '${slot.slotName}' is not allowed.")
            }
            if (slot.plannedTime.isBlank()) {
                throw IllegalArgumentException("Delivery time is required for slot '${slot.slotName}'.")
            }
            if (slot.items.isEmpty()) {
                throw IllegalArgumentException("At least one product is required in slot '${slot.slotName}'.")
            }
            for (item in slot.items) {
                if (item.menuItemId.isBlank()) {
                    throw IllegalArgumentException("Product identifier is required in slot '${slot.slotName}'.")
                }
                if (item.scheduledQty <= 0) {
                    throw IllegalArgumentException("Planned quantity must be positive for '${item.menuItemNameSnapshot}' in slot '${slot.slotName}'.")
                }
            }
        }
        if (schedule.effectiveFromDate.isNotBlank() && schedule.effectiveToDate.isNotBlank()) {
            if (schedule.effectiveToDate < schedule.effectiveFromDate) {
                throw IllegalArgumentException("Effective end date cannot precede effective start date.")
            }
        }
    }

    private fun validateDelivery(delivery: CorporateDelivery) {
        if (delivery.customerId.isBlank()) {
            throw IllegalArgumentException("Customer ID is required for delivery.")
        }
        if (delivery.deliveryDate.isBlank()) {
            throw IllegalArgumentException("Delivery date is required.")
        }
        if (delivery.items.isEmpty()) {
            throw IllegalArgumentException("At least one product line is required.")
        }
        for (item in delivery.items) {
            if (item.menuItemId.isBlank()) {
                throw IllegalArgumentException("Product identifier is required.")
            }
            if (item.deliveredQty < 0) {
                throw IllegalArgumentException("Delivered quantity cannot be negative.")
            }
        }
    }
}
