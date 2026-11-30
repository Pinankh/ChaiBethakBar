package com.pinankh.chaibethakbar.ui.reports

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pinankh.chaibethakbar.data.PosRepository
import com.pinankh.chaibethakbar.model.*
import com.pinankh.chaibethakbar.util.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PosRepository.getInstance()

    private val initialTodayIST = LocalDate.now(ZoneId.of("Asia/Kolkata"))
        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))

    private val _selectedDate = MutableStateFlow(initialTodayIST)
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _dateRangeType = MutableStateFlow("TODAY") // TODAY, YESTERDAY, THIS_WEEK, THIS_MONTH, CUSTOM
    val dateRangeType: StateFlow<String> = _dateRangeType.asStateFlow()

    private val _customStartDate = MutableStateFlow(initialTodayIST)
    val customStartDate: StateFlow<String> = _customStartDate.asStateFlow()

    private val _customEndDate = MutableStateFlow(initialTodayIST)
    val customEndDate: StateFlow<String> = _customEndDate.asStateFlow()

    private val _selectedSupplierFilter = MutableStateFlow("")
    val selectedSupplierFilter: StateFlow<String> = _selectedSupplierFilter.asStateFlow()

    private val _orderTypeFilter = MutableStateFlow("ALL") // ALL, DINE_IN, TAKEAWAY
    val orderTypeFilter: StateFlow<String> = _orderTypeFilter.asStateFlow()

    private val _paymentModeFilter = MutableStateFlow("ALL") // ALL, CASH, ONLINE
    val paymentModeFilter: StateFlow<String> = _paymentModeFilter.asStateFlow()

    val outletConfig: StateFlow<OutletConfig?> = repository.getOutletConfigFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val dailyOrders: StateFlow<List<PosOrder>> = _selectedDate.flatMapLatest { dateStr ->
        repository.getDailyOrdersFlow(dateStr)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reportSummary: StateFlow<DailyReportSummary> = dailyOrders.map { orders ->
        ReportCalculator.calculateDailyReport(orders)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DailyReportSummary())

    val filteredHistoryOrders: StateFlow<List<PosOrder>> = combine(
        dailyOrders,
        orderTypeFilter,
        paymentModeFilter
    ) { orders, typeFilter, modeFilter ->
        orders.filter { order ->
            val matchType = when (typeFilter) {
                "DINE_IN" -> order.orderType.equals("DINE_IN", ignoreCase = true)
                "TAKEAWAY" -> order.orderType.equals("TAKEAWAY", ignoreCase = true)
                else -> true
            }
            val matchMode = when (modeFilter) {
                "CASH" -> order.paymentMode.equals("CASH", ignoreCase = true)
                "ONLINE" -> order.paymentMode.equals("ONLINE", ignoreCase = true)
                else -> true
            }
            matchType && matchMode
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All entities for Phase 13 Reports
    val allPurchases: StateFlow<List<Purchase>> = repository.getPurchasesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSuppliers: StateFlow<List<Supplier>> = repository.observeSuppliers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allInventoryItems: StateFlow<List<InventoryItem>> = repository.observeInventoryItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStockMovements: StateFlow<List<StockMovement>> = repository.observeAllStockMovements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSupplierPayments: StateFlow<List<SupplierPayment>> = repository.observeAllSupplierPayments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allOrders: StateFlow<List<PosOrder>> = repository.observeAllOrders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Phase 13 Summaries
    val purchaseReportSummary: StateFlow<PurchaseReportSummary> = combine(
        allPurchases,
        combine(_dateRangeType, _customStartDate, _customEndDate, _selectedSupplierFilter) { r, s, e, sup ->
            PurchaseFilterTuple(r, s, e, sup)
        }
    ) { purchases, tuple ->
        BusinessReportCalculator.calculatePurchaseReport(purchases, tuple.range, tuple.start, tuple.end, tuple.supplierId.ifBlank { null })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PurchaseReportSummary())

    val supplierOutstandingSummaries: StateFlow<List<SupplierOutstandingSummary>> = combine(
        allSuppliers,
        allPurchases,
        allSupplierPayments,
        combine(_dateRangeType, _customStartDate, _customEndDate) { r, s, e -> DateTuple(r, s, e) }
    ) { suppliers, purchases, payments, tuple ->
        BusinessReportCalculator.calculateSupplierOutstandingReports(suppliers, purchases, payments, tuple.range, tuple.start, tuple.end)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inventoryValuations: StateFlow<List<InventoryValuationSummary>> = combine(
        allInventoryItems,
        allPurchases
    ) { items, purchases ->
        BusinessReportCalculator.calculateInventoryValuation(items, purchases)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val consumptionReportSummary: StateFlow<ConsumptionReportSummary> = combine(
        allStockMovements,
        inventoryValuations,
        combine(_dateRangeType, _customStartDate, _customEndDate) { r, s, e -> DateTuple(r, s, e) }
    ) { movements, valuations, tuple ->
        val valuationMap = valuations.associate { it.inventoryItemId to it.weightedAvgCostPaise }
        BusinessReportCalculator.calculateConsumptionReport(movements, tuple.range, tuple.start, tuple.end, valuationMap)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ConsumptionReportSummary())

    val businessDashboardSummary: StateFlow<BusinessDashboardSummary> = combine(
        allOrders,
        allPurchases,
        allSupplierPayments,
        allStockMovements,
        combine(allInventoryItems, _dateRangeType, _customStartDate, _customEndDate) { items, r, s, e ->
            DashboardTuple(items, r, s, e)
        }
    ) { orders, purchases, payments, movements, tuple ->
        BusinessReportCalculator.calculateBusinessSummary(orders, purchases, payments, movements, tuple.items, tuple.r, tuple.s, tuple.e)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BusinessDashboardSummary())

    fun setSelectedDate(dateStr: String) {
        if (dateStr.isNotBlank() && _selectedDate.value != dateStr) {
            _selectedDate.value = dateStr
        }
    }

    fun setDateRangeType(range: String) {
        _dateRangeType.value = range
    }

    fun setCustomStartDate(date: String) {
        _customStartDate.value = date
    }

    fun setCustomEndDate(date: String) {
        _customEndDate.value = date
    }

    fun setSelectedSupplierFilter(supplierId: String) {
        _selectedSupplierFilter.value = supplierId
    }

    fun setOrderTypeFilter(filter: String) {
        _orderTypeFilter.value = filter
    }

    fun setPaymentModeFilter(filter: String) {
        _paymentModeFilter.value = filter
    }

    private data class PurchaseFilterTuple(val range: String, val start: String, val end: String, val supplierId: String)
    private data class DateTuple(val range: String, val start: String, val end: String)
    private data class DashboardTuple(val items: List<InventoryItem>, val r: String, val s: String, val e: String)
}
