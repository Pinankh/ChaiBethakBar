package com.pinankh.chaibethakbar.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

data class OutletConfig(
    @DocumentId val id: String = "default",
    val outletName: String = "Chai Bathak Bar",
    val addressLine1: String = "",
    val cityPincode: String = "",
    val phone: String = "",
    val gstin: String = "",
    val fssaiNo: String = "",
    val billPrefix: String = "CBB",
    val defaultParcelChargePaise: Long = 0L,
    val dailyTokenDate: String = "",
    val lastTokenNumber: Int = 0
)

data class TableModel(
    @DocumentId val id: String = "",
    val label: String = "",
    val zone: String = "",
    val capacity: Int = 0,
    val status: String = "AVAILABLE", // AVAILABLE, OCCUPIED, BILLED
    val activeOrderId: String = "",
    val activeTotalPaise: Long = 0L,
    val openedAt: Timestamp? = null
)

data class MenuItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "", // Chai, Coffee, Snacks, Mocktails, Combos
    val pricePaise: Long = 0L,
    val taxType: String = "NONE", // NONE, GST, VAT
    val taxPercent: Int = 0,
    val isVeg: Boolean = true,
    val inStock: Boolean = true,
    val sortOrder: Int = 0
)

data class OrderItem(
    val menuItemId: String = "",
    val name: String = "",
    val unitPricePaise: Long = 0L,
    val taxType: String = "NONE", // NONE, GST, VAT
    val taxPercent: Int = 0,
    val qty: Int = 0,
    val sentQty: Int = 0, // On-screen kitchen tracking
    val notes: String = ""
)

data class PosOrder(
    @DocumentId val id: String = "",
    val orderType: String = "DINE_IN", // DINE_IN or TAKEAWAY
    val tokenNo: Int = 0, // 0 for DINE_IN, 1, 2, 3... for TAKEAWAY
    val customerName: String = "",
    val billNo: String = "",
    val tableId: String = "",
    val tableLabel: String = "",
    val status: String = "OPEN", // OPEN, PAID, CANCELLED
    val handoverStatus: String = "", // PREPARING or HANDED_OVER for TAKEAWAY
    val items: List<OrderItem> = emptyList(),
    val subtotalPaise: Long = 0L,
    val parcelChargePaise: Long = 0L,
    val discountPaise: Long = 0L,
    val discountReason: String = "",
    val cgstPaise: Long = 0L,
    val sgstPaise: Long = 0L,
    val vatPaise: Long = 0L,
    val roundOffPaise: Long = 0L,
    val totalPaise: Long = 0L,
    val paymentMode: String = "", // Strictly ONLINE or CASH
    val cancelReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val closedAt: Timestamp? = null
)

data class Category(
    @DocumentId val categoryId: String = "",
    val name: String = "",
    val description: String = "",
    val categoryType: String = "MENU", // MENU or INVENTORY
    @get:PropertyName("isActive") @set:PropertyName("isActive") var isActive: Boolean = true,
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    @PropertyName("active")
    fun getActiveField(): Boolean = isActive

    @PropertyName("active")
    fun setActiveField(value: Boolean) {
        isActive = value
    }
}

data class InventoryItem(
    @DocumentId val inventoryItemId: String = "",
    val name: String = "",
    val description: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val itemType: String = "OTHER", // INGREDIENT, RESALE_PRODUCT, PACKAGING, CONSUMABLE, OTHER
    val baseUnit: String = "",
    val purchaseUnit: String = "",
    val conversionFactor: Long = 1L,
    val currentStockBaseUnits: Long = 0L,
    val minimumStockBaseUnits: Long = 0L,
    val openingStockBaseUnits: Long = 0L,
    val defaultPurchaseRatePaise: Long = 0L,
    @get:PropertyName("isActive") @set:PropertyName("isActive") var isActive: Boolean = true,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    @PropertyName("active")
    fun getActiveField(): Boolean = isActive

    @PropertyName("active")
    fun setActiveField(value: Boolean) {
        isActive = value
    }
}

data class Supplier(
    @DocumentId val supplierId: String = "",
    val name: String = "",
    val contactPerson: String = "",
    val phone: String = "",
    val alternatePhone: String = "",
    val email: String = "",
    val address: String = "",
    val city: String = "",
    val state: String = "",
    val pincode: String = "",
    val gstin: String = "",
    val notes: String = "",
    @get:PropertyName("isActive") @set:PropertyName("isActive") var isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    @PropertyName("active")
    fun getActiveField(): Boolean = isActive

    @PropertyName("active")
    fun setActiveField(value: Boolean) {
        isActive = value
    }
}

data class PurchaseLine(
    val lineId: String = java.util.UUID.randomUUID().toString(),
    val inventoryItemId: String = "",
    val inventoryItemName: String = "",
    val categoryName: String = "",
    val itemType: String = "",
    val purchaseUnit: String = "",
    val baseUnit: String = "",
    val conversionFactor: Long = 1L,
    val quantity: Int = 0,
    val baseQuantity: Long = 0L,
    val ratePaise: Long = 0L,
    val discountPaise: Long = 0L,
    val taxType: String = "NONE", // NONE, GST
    val taxPercent: Int = 0,
    val cgstPaise: Long = 0L,
    val sgstPaise: Long = 0L,
    val totalPaise: Long = 0L
)

data class SupplierSnapshot(
    val supplierId: String = "",
    val name: String = "",
    val contactPerson: String = "",
    val phone: String = "",
    val gstin: String = "",
    val address: String = ""
)

data class Purchase(
    @DocumentId val purchaseId: String = "",
    val supplierId: String = "",
    val supplierSnapshot: SupplierSnapshot = SupplierSnapshot(),
    val invoiceNumber: String = "",
    val purchaseDate: String = "",
    val status: String = "DRAFT", // DRAFT, POSTED, CANCELLED
    val items: List<PurchaseLine> = emptyList(),
    val subtotalPaise: Long = 0L,
    val discountPaise: Long = 0L,
    val taxPaise: Long = 0L,
    val totalPaise: Long = 0L,
    val paidAmountPaise: Long = 0L,
    val outstandingAmountPaise: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
    val postedAt: Timestamp? = null,
    val cancelledAt: Timestamp? = null
)

data class RecipeContribution(
    val menuItemId: String = "",
    val menuItemName: String = "",
    val recipeId: String = "",
    val recipeVersion: Int = 1,
    val orderedMenuQty: Int = 0,
    val ingredientQtyPerUnit: Long = 0L,
    val totalContributionBaseUnits: Long = 0L,
    val baseUnit: String = ""
)

data class StockMovement(
    @DocumentId val movementId: String = "",
    val inventoryItemId: String = "",
    val purchaseId: String = "",
    val movementType: String = "PURCHASE_IN", // PURCHASE_IN, PURCHASE_REVERSAL_OUT, STOCK_ADJUSTMENT_IN, STOCK_ADJUSTMENT_OUT, DAMAGE_OUT, EXPIRY_OUT, PURCHASE_RETURN_OUT, SALE_OUT, SALE_REVERSAL_IN
    val quantityBaseUnits: Long = 0L,
    val itemSnapshotName: String = "",
    val baseUnit: String = "",
    val reason: String = "",
    val notes: String = "",
    val referenceNumber: String = "",
    val ownerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val operationTimestamp: Timestamp? = null,
    val orderId: String = "",
    val orderLineId: String = "",
    val recipeId: String = "",
    val recipeVersion: Int = 0,
    val contributions: List<RecipeContribution> = emptyList()
)

data class RecipeIngredient(
    val inventoryItemId: String = "",
    val inventoryItemNameSnapshot: String = "",
    val quantityBaseUnits: Long = 0L,
    val baseUnitSnapshot: String = ""
)

data class Recipe(
    @DocumentId val recipeId: String = "",
    val menuItemId: String = "",
    val menuItemNameSnapshot: String = "",
    val recipeName: String = "",
    val description: String = "",
    val ingredients: List<RecipeIngredient> = emptyList(),
    @get:PropertyName("isActive") @set:PropertyName("isActive") var isActive: Boolean = true,
    val version: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val ownerId: String = ""
) {
    @PropertyName("active")
    fun getActiveField(): Boolean = isActive

    @PropertyName("active")
    fun setActiveField(value: Boolean) {
        isActive = value
    }
}

data class SupplierPayment(
    @DocumentId val paymentId: String = "",
    val supplierId: String = "",
    val supplierNameSnapshot: String = "",
    val purchaseId: String = "",
    val amountPaise: Long = 0L,
    val paymentMode: String = "CASH", // CASH or ONLINE
    val paymentDate: String = "",
    val referenceNumber: String = "",
    val notes: String = "",
    val ownerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
