package com.pinankh.chaibethakbar.ui.supplier

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.pinankh.chaibethakbar.data.PosRepository
import com.pinankh.chaibethakbar.model.Purchase
import com.pinankh.chaibethakbar.model.Supplier
import com.pinankh.chaibethakbar.model.SupplierPayment
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SupplierPaymentViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PosRepository.getInstance()

    val suppliers: StateFlow<List<Supplier>> = repository.observeActiveSuppliers()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _selectedSupplier = MutableStateFlow<Supplier?>(null)
    val selectedSupplier: StateFlow<Supplier?> = _selectedSupplier.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val supplierPurchases: StateFlow<List<Purchase>> = _selectedSupplier
        .flatMapLatest { supplier ->
            if (supplier == null) flowOf(emptyList())
            else repository.observePurchasesForSupplier(supplier.supplierId)
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val supplierPayments: StateFlow<List<SupplierPayment>> = _selectedSupplier
        .flatMapLatest { supplier ->
            if (supplier == null) flowOf(emptyList())
            else repository.observeSupplierPayments(supplier.supplierId)
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    fun selectSupplier(supplier: Supplier?) {
        _selectedSupplier.value = supplier
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    fun submitPayment(
        supplier: Supplier,
        purchase: Purchase?,
        amountStr: String,
        paymentMode: String,
        referenceNumber: String,
        notes: String
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            clearMessages()
            try {
                val amountDouble = amountStr.toDoubleOrNull()
                if (amountDouble == null || amountDouble <= 0) {
                    _errorMessage.value = "Amount must be greater than zero."
                    return@launch
                }

                val amountPaise = (amountDouble * 100).toLong()

                if (purchase != null) {
                    if (purchase.status != "POSTED") {
                        _errorMessage.value = "Cannot pay against a cancelled or draft purchase."
                        return@launch
                    }
                    if (amountPaise > purchase.outstandingAmountPaise) {
                        _errorMessage.value = "Payment amount cannot exceed outstanding balance of the purchase."
                        return@launch
                    }
                }

                val ownerId = FirebaseAuth.getInstance().currentUser?.uid ?: ""
                val paymentId = java.util.UUID.randomUUID().toString()

                val payment = SupplierPayment(
                    paymentId = paymentId,
                    supplierId = supplier.supplierId,
                    supplierNameSnapshot = supplier.name,
                    purchaseId = purchase?.purchaseId ?: "",
                    amountPaise = amountPaise,
                    paymentMode = paymentMode,
                    paymentDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date()),
                    referenceNumber = referenceNumber.trim(),
                    notes = notes.trim(),
                    ownerId = ownerId
                )

                repository.addSupplierPayment(payment)
                _successMessage.value = "Payment recorded successfully."
            } catch (e: Exception) {
                if (e is com.google.firebase.firestore.FirebaseFirestoreException && e.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.ABORTED) {
                    _errorMessage.value = "Payment conflict: ${e.message}"
                } else {
                    _errorMessage.value = "Error: ${e.message}"
                }
            } finally {
                _isLoading.value = false
            }
        }
    }
}
