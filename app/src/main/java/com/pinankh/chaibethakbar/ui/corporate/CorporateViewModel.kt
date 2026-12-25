package com.pinankh.chaibethakbar.ui.corporate

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pinankh.chaibethakbar.data.CorporateRepository
import com.pinankh.chaibethakbar.model.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CorporateViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CorporateRepository.getInstance()

    init {
        viewModelScope.launch {
            try {
                repository.seedDemoCorporateCustomers()
            } catch (_: Exception) {}
        }
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _showActiveOnly = MutableStateFlow(true)
    val showActiveOnly: StateFlow<Boolean> = _showActiveOnly.asStateFlow()

    val corporateCustomers: StateFlow<List<CorporateCustomer>> = combine(
        repository.observeCorporateCustomers(),
        _searchQuery,
        _showActiveOnly
    ) { allCustomers, query, activeOnly ->
        val filteredActive = if (activeOnly) {
            allCustomers.filter { it.isActive }
        } else {
            allCustomers
        }

        if (query.isBlank()) {
            filteredActive
        } else {
            val q = query.trim().lowercase()
            filteredActive.filter {
                it.companyName.lowercase().contains(q) ||
                        it.contactPerson.lowercase().contains(q) ||
                        it.phone.contains(q) ||
                        it.email.lowercase().contains(q) ||
                        it.deliveryAddress.lowercase().contains(q)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    // Selected customer detail flows
    private val _selectedCustomerId = MutableStateFlow("")
    val selectedCustomer: StateFlow<CorporateCustomer?> = _selectedCustomerId
        .flatMapLatest { id -> repository.observeCorporateCustomer(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedCustomerDeliveries: StateFlow<List<CorporateDelivery>> = _selectedCustomerId
        .flatMapLatest { id -> repository.observeCorporateDeliveries(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedCustomerInvoices: StateFlow<List<CorporateInvoice>> = _selectedCustomerId
        .flatMapLatest { id -> repository.observeCorporateInvoices(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedCustomerLedger: StateFlow<List<CorporateLedgerEntry>> = _selectedCustomerId
        .flatMapLatest { id -> repository.observeCorporateLedger(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedCustomerPayments: StateFlow<List<CorporatePayment>> = _selectedCustomerId
        .flatMapLatest { id -> repository.observeCorporatePayments(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedCustomerAllocations: StateFlow<List<CorporatePaymentAllocation>> = _selectedCustomerId
        .flatMapLatest { id -> repository.observeCorporatePaymentAllocations(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedCustomerSchedules: StateFlow<List<CorporateSchedule>> = _selectedCustomerId
        .flatMapLatest { id -> repository.observeCorporateSchedules(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSelectedCustomerId(customerId: String) {
        _selectedCustomerId.value = customerId
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setShowActiveOnly(activeOnly: Boolean) {
        _showActiveOnly.value = activeOnly
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    fun saveCorporateCustomer(customer: CorporateCustomer, isEdit: Boolean) {
        if (_isLoading.value) return
        _isLoading.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                if (isEdit) {
                    repository.updateCorporateCustomer(customer)
                    _successMessage.value = "Corporate company '${customer.companyName}' updated successfully."
                } else {
                    repository.addCorporateCustomer(customer)
                    _successMessage.value = "Corporate company '${customer.companyName}' added successfully."
                }
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to save corporate company."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun toggleCustomerActive(customerId: String, currentActive: Boolean) {
        viewModelScope.launch {
            try {
                repository.setCorporateCustomerActive(customerId, !currentActive)
                _successMessage.value = if (currentActive) "Company deactivated (historical records preserved)." else "Company activated."
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to update company status."
            }
        }
    }

    fun saveCorporateSchedule(schedule: CorporateSchedule, isEdit: Boolean) {
        if (_isLoading.value) return
        _isLoading.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                if (isEdit) {
                    repository.updateCorporateSchedule(schedule)
                    _successMessage.value = "Delivery schedule '${schedule.scheduleName}' updated successfully."
                } else {
                    repository.addCorporateSchedule(schedule)
                    _successMessage.value = "Delivery schedule '${schedule.scheduleName}' created successfully."
                }
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to save delivery schedule."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun toggleScheduleActive(scheduleId: String, currentActive: Boolean) {
        viewModelScope.launch {
            try {
                repository.setScheduleActive(scheduleId, !currentActive)
                _successMessage.value = if (currentActive) "Schedule deactivated." else "Schedule activated."
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to update schedule status."
            }
        }
    }

    fun saveCorporateDelivery(delivery: CorporateDelivery, isEdit: Boolean) {
        if (_isLoading.value) return
        _isLoading.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                if (isEdit) {
                    repository.updateCorporateDelivery(delivery)
                    _successMessage.value = "Delivery draft updated successfully."
                } else {
                    repository.addCorporateDelivery(delivery)
                    _successMessage.value = "Delivery draft created successfully."
                }
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to save delivery."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun confirmCorporateDelivery(deliveryId: String) {
        if (_isLoading.value) return
        _isLoading.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                repository.confirmCorporateDelivery(deliveryId)
                _successMessage.value = "Delivery successfully confirmed (Inventory & Ledger updated)."
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to confirm delivery."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun generateMonthlyInvoice(customerId: String, billingMonth: String) {
        if (_isLoading.value) return
        _isLoading.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                repository.generateMonthlyInvoice(customerId, billingMonth)
                _successMessage.value = "Monthly invoice generated for $billingMonth."
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to generate invoice."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun finalizeInvoice(invoiceId: String) {
        if (_isLoading.value) return
        _isLoading.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                repository.finalizeInvoice(invoiceId)
                _successMessage.value = "Invoice finalized successfully."
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to finalize invoice."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun recordPayment(payment: CorporatePayment, allocations: List<CorporatePaymentAllocation>, idempotencyKey: String) {
        if (_isLoading.value) return
        _isLoading.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                repository.recordCorporatePayment(payment, allocations, idempotencyKey)
                _successMessage.value = "Payment successfully recorded and allocated."
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to record payment."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun allocateCredit(customerId: String, invoiceId: String, allocatePaise: Long, paymentId: String? = null) {
        if (_isLoading.value) return
        _isLoading.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                repository.allocateCorporateCredit(customerId, invoiceId, allocatePaise, paymentId)
                _successMessage.value = "Credit successfully allocated to invoice."
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to allocate credit."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun reversePayment(paymentId: String, reason: String = "Administrative reversal") {
        if (_isLoading.value) return
        _isLoading.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                repository.reverseCorporatePayment(paymentId, reason)
                _successMessage.value = "Payment successfully reversed."
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to reverse payment."
            } finally {
                _isLoading.value = false
            }
        }
    }

    suspend fun loadActiveMenuItems(): List<MenuItem> {
        return try {
            repository.getActiveMenuItems()
        } catch (_: Exception) {
            emptyList()
        }
    }
}
