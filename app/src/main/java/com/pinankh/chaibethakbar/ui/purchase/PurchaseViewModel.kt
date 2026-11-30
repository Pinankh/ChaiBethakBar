package com.pinankh.chaibethakbar.ui.purchase

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pinankh.chaibethakbar.data.PosRepository
import com.pinankh.chaibethakbar.model.InventoryItem
import com.pinankh.chaibethakbar.model.Purchase
import com.pinankh.chaibethakbar.model.PurchaseLine
import com.pinankh.chaibethakbar.model.Supplier
import com.pinankh.chaibethakbar.model.SupplierSnapshot
import com.pinankh.chaibethakbar.util.PurchaseCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PurchaseUiState(
    val purchases: List<Purchase> = emptyList(),
    val suppliers: List<Supplier> = emptyList(),
    val inventoryItems: List<InventoryItem> = emptyList(),
    val activeSuppliers: List<Supplier> = emptyList(),
    val activeInventoryItems: List<InventoryItem> = emptyList(),
    val currentPurchase: Purchase? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

class PurchaseViewModel(
    private val repository: PosRepository = PosRepository.getInstance()
) : ViewModel() {

    private val _uiState = MutableStateFlow(PurchaseUiState(isLoading = true))
    val uiState: StateFlow<PurchaseUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            repository.getPurchasesFlow().collect { purchases ->
                _uiState.update { it.copy(purchases = purchases, isLoading = false) }
            }
        }
        viewModelScope.launch {
            repository.observeActiveSuppliers().collect { suppliers ->
                _uiState.update { it.copy(activeSuppliers = suppliers) }
            }
        }
        viewModelScope.launch {
            repository.observeSuppliers().collect { suppliers ->
                _uiState.update { it.copy(suppliers = suppliers) }
            }
        }
        viewModelScope.launch {
            repository.observeInventoryItems().collect { items ->
                val activeItems = items.filter { it.isActive }
                _uiState.update {
                    it.copy(
                        inventoryItems = items,
                        activeInventoryItems = activeItems
                    )
                }
            }
        }
    }

    fun startNewPurchase() {
        _uiState.update {
            it.copy(
                currentPurchase = Purchase(),
                error = null
            )
        }
    }

    fun selectPurchase(purchase: Purchase) {
        _uiState.update {
            it.copy(
                currentPurchase = purchase,
                error = null
            )
        }
    }

    fun clearCurrentPurchase() {
        _uiState.update {
            it.copy(currentPurchase = null, error = null)
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun updateCurrentPurchaseSupplier(supplier: Supplier) {
        val current = _uiState.value.currentPurchase ?: return
        val snapshot = SupplierSnapshot(
            supplierId = supplier.supplierId,
            name = supplier.name,
            contactPerson = supplier.contactPerson,
            phone = supplier.phone,
            gstin = supplier.gstin,
            address = "${supplier.address}, ${supplier.city}, ${supplier.state} ${supplier.pincode}".trimEnd(',', ' ')
        )
        _uiState.update {
            it.copy(currentPurchase = current.copy(
                supplierId = supplier.supplierId,
                supplierSnapshot = snapshot
            ))
        }
    }

    fun updateCurrentPurchaseDetails(invoiceNumber: String, purchaseDate: String, notes: String) {
        val current = _uiState.value.currentPurchase ?: return
        _uiState.update {
            it.copy(currentPurchase = current.copy(
                invoiceNumber = invoiceNumber,
                purchaseDate = purchaseDate,
                notes = notes
            ))
        }
    }

    fun addPurchaseLine(
        inventoryItem: InventoryItem,
        quantity: Int,
        ratePaise: Long,
        discountPaise: Long,
        taxType: String,
        taxPercent: Int
    ) {
        val current = _uiState.value.currentPurchase ?: return

        try {
            val baseQuantity = PurchaseCalculator.calculateBaseQuantity(quantity, inventoryItem.conversionFactor)
            val lineResult = PurchaseCalculator.calculateLineTotal(quantity, ratePaise, discountPaise, taxType, taxPercent)

            val line = PurchaseLine(
                inventoryItemId = inventoryItem.inventoryItemId,
                inventoryItemName = inventoryItem.name,
                categoryName = inventoryItem.categoryName,
                itemType = inventoryItem.itemType,
                purchaseUnit = inventoryItem.purchaseUnit,
                baseUnit = inventoryItem.baseUnit,
                conversionFactor = inventoryItem.conversionFactor,
                quantity = quantity,
                baseQuantity = baseQuantity,
                ratePaise = ratePaise,
                discountPaise = discountPaise,
                taxType = taxType,
                taxPercent = taxPercent,
                cgstPaise = lineResult.cgstPaise,
                sgstPaise = lineResult.sgstPaise,
                totalPaise = lineResult.totalPaise
            )

            val newItems = current.items + line
            updatePurchaseTotals(current.copy(items = newItems))

        } catch (e: Exception) {
            _uiState.update { it.copy(error = e.message) }
        }
    }

    fun removePurchaseLine(index: Int) {
        val current = _uiState.value.currentPurchase ?: return
        if (index in current.items.indices) {
            val newItems = current.items.toMutableList().apply { removeAt(index) }
            updatePurchaseTotals(current.copy(items = newItems))
        }
    }

    private fun updatePurchaseTotals(purchase: Purchase) {
        val result = PurchaseCalculator.calculatePurchaseTotal(purchase.items, purchase.discountPaise)
        _uiState.update {
            it.copy(currentPurchase = purchase.copy(
                subtotalPaise = result.subtotalPaise,
                taxPaise = result.taxPaise,
                totalPaise = result.totalPaise,
                // discountPaise remains what it is
            ))
        }
    }

    fun saveDraft() {
        val current = _uiState.value.currentPurchase ?: return
        if (current.supplierId.isBlank()) {
            _uiState.update { it.copy(error = "Please select a supplier") }
            return
        }

        viewModelScope.launch {
            try {
                repository.saveDraftPurchase(current)
                clearCurrentPurchase()
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Failed to save draft: ${e.message}") }
            }
        }
    }

    fun postPurchase() {
        val current = _uiState.value.currentPurchase ?: return
        if (current.status != "DRAFT") {
            _uiState.update { it.copy(error = "Only DRAFT purchases can be posted") }
            return
        }
        if (current.supplierId.isBlank()) {
            _uiState.update { it.copy(error = "Please select a supplier") }
            return
        }
        if (current.items.isEmpty()) {
            _uiState.update { it.copy(error = "Cannot post purchase without items") }
            return
        }

        viewModelScope.launch {
            try {
                // Ensure it is saved as draft first, or just post directly.
                // Post requires the purchase ID to exist in DB (or we can just give it an ID if it's new, but typically we draft then post).
                var purchaseToPost = current
                if (purchaseToPost.purchaseId.isBlank()) {
                    val id = repository.saveDraftPurchase(purchaseToPost)
                    purchaseToPost = purchaseToPost.copy(purchaseId = id)
                }

                repository.postPurchase(purchaseToPost)
                clearCurrentPurchase()
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Failed to post purchase: ${e.message}") }
            }
        }
    }

    fun cancelPurchase(purchaseId: String) {
        viewModelScope.launch {
            try {
                repository.cancelPurchase(purchaseId)
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Failed to cancel purchase: ${e.message}") }
            }
        }
    }
}
