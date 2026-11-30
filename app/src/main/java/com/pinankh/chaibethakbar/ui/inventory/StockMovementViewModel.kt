package com.pinankh.chaibethakbar.ui.inventory

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.pinankh.chaibethakbar.data.PosRepository
import com.pinankh.chaibethakbar.model.InventoryItem
import com.pinankh.chaibethakbar.model.StockMovement
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class StockMovementViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PosRepository.getInstance()

    val inventoryItems: StateFlow<List<InventoryItem>> = repository.observeInventoryItems()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val stockMovements: StateFlow<List<StockMovement>> = repository.observeStockMovements()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    fun submitStockAdjustment(
        inventoryItem: InventoryItem,
        movementType: String,
        quantityStr: String,
        reason: String,
        notes: String,
        referenceNumber: String
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            clearMessages()
            try {
                val quantity = quantityStr.toLongOrNull()
                if (quantity == null || quantity <= 0) {
                    _errorMessage.value = "Quantity must be greater than zero."
                    return@launch
                }

                val requiresReason = listOf("DAMAGE_OUT", "EXPIRY_OUT", "STOCK_ADJUSTMENT_IN", "STOCK_ADJUSTMENT_OUT")
                if (requiresReason.contains(movementType) && reason.isBlank()) {
                    _errorMessage.value = "Reason is required for this adjustment type."
                    return@launch
                }

                val ownerId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
                val movementId = java.util.UUID.randomUUID().toString()

                val movement = StockMovement(
                    movementId = movementId,
                    inventoryItemId = inventoryItem.inventoryItemId,
                    movementType = movementType,
                    quantityBaseUnits = quantity,
                    itemSnapshotName = inventoryItem.name,
                    baseUnit = inventoryItem.baseUnit,
                    reason = reason.trim(),
                    notes = notes.trim(),
                    referenceNumber = referenceNumber.trim(),
                    ownerId = ownerId
                )

                repository.addStockMovement(movement)
                _successMessage.value = "Stock adjustment saved successfully."
            } catch (e: Exception) {
                _errorMessage.value = "Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
}
