package com.pinankh.chaibethakbar.ui.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pinankh.chaibethakbar.model.*
import com.pinankh.chaibethakbar.ui.components.DigitalBillDialog
import com.pinankh.chaibethakbar.util.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyReportsScreen(
    viewModel: ReportsViewModel,
    onBack: () -> Unit
) {
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val reportSummary by viewModel.reportSummary.collectAsStateWithLifecycle()
    val filteredHistoryOrders by viewModel.filteredHistoryOrders.collectAsStateWithLifecycle()
    val outletConfig by viewModel.outletConfig.collectAsStateWithLifecycle()
    val orderTypeFilter by viewModel.orderTypeFilter.collectAsStateWithLifecycle()
    val paymentModeFilter by viewModel.paymentModeFilter.collectAsStateWithLifecycle()

    val dateRangeType by viewModel.dateRangeType.collectAsStateWithLifecycle()
    val selectedSupplierFilter by viewModel.selectedSupplierFilter.collectAsStateWithLifecycle()

    val purchaseReportSummary by viewModel.purchaseReportSummary.collectAsStateWithLifecycle()
    val supplierOutstandingSummaries by viewModel.supplierOutstandingSummaries.collectAsStateWithLifecycle()
    val inventoryValuations by viewModel.inventoryValuations.collectAsStateWithLifecycle()
    val consumptionReportSummary by viewModel.consumptionReportSummary.collectAsStateWithLifecycle()
    val businessDashboardSummary by viewModel.businessDashboardSummary.collectAsStateWithLifecycle()
    val allSuppliers by viewModel.allSuppliers.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(0) }

    DailyReportsScreenContent(
        selectedDate = selectedDate,
        summary = reportSummary,
        historyOrders = filteredHistoryOrders,
        outletConfig = outletConfig,
        selectedTab = selectedTab,
        onTabSelected = { selectedTab = it },
        dateRangeType = dateRangeType,
        onDateRangeTypeChange = { viewModel.setDateRangeType(it) },
        supplierFilter = selectedSupplierFilter,
        suppliersList = allSuppliers,
        purchaseReportSummary = purchaseReportSummary,
        supplierOutstandingSummaries = supplierOutstandingSummaries,
        inventoryValuations = inventoryValuations,
        consumptionReportSummary = consumptionReportSummary,
        businessDashboardSummary = businessDashboardSummary,
        onBack = onBack,
        onDateSelected = { dateStr -> viewModel.setSelectedDate(dateStr) },
        onOrderTypeFilterChange = { filter -> viewModel.setOrderTypeFilter(filter) },
        onPaymentModeFilterChange = { filter -> viewModel.setPaymentModeFilter(filter) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyReportsScreenContent(
    selectedDate: String,
    summary: DailyReportSummary,
    historyOrders: List<PosOrder>,
    outletConfig: OutletConfig?,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    dateRangeType: String,
    onDateRangeTypeChange: (String) -> Unit,
    supplierFilter: String,
    suppliersList: List<Supplier>,
    purchaseReportSummary: PurchaseReportSummary,
    supplierOutstandingSummaries: List<SupplierOutstandingSummary>,
    inventoryValuations: List<InventoryValuationSummary>,
    consumptionReportSummary: ConsumptionReportSummary,
    businessDashboardSummary: BusinessDashboardSummary,
    onBack: () -> Unit,
    onDateSelected: (String) -> Unit,
    onOrderTypeFilterChange: (String) -> Unit,
    onPaymentModeFilterChange: (String) -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedOrderForBillDialog by remember { mutableStateOf<PosOrder?>(null) }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = System.currentTimeMillis()
    )

    val todayIST = LocalDate.now(ZoneId.of("Asia/Kolkata")).format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
    val isToday = selectedDate == todayIST
    val displayDateLabel = if (isToday) "Today ($selectedDate)" else selectedDate

    Scaffold(
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                TopAppBar(
                    title = { Text("Café Business & Operations Reports", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        if (selectedTab == 0) {
                            Button(
                                onClick = { showDatePicker = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(displayDateLabel, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
                )

                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 16.dp,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    val tabs = listOf("Daily Sales", "Purchases", "Suppliers", "Inventory", "Consumption", "Dashboard")
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { onTabSelected(index) },
                            text = { Text(title, fontWeight = FontWeight.Bold) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (selectedTab in 1..5) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Date Range Filter (Active Supplier: ${supplierFilter.ifBlank { "All" }}, Total Suppliers: ${suppliersList.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val ranges = listOf("TODAY" to "Today", "YESTERDAY" to "Yesterday", "THIS_WEEK" to "This Week", "THIS_MONTH" to "This Month")
                                ranges.forEach { (code, label) ->
                                    FilterChip(
                                        selected = dateRangeType == code,
                                        onClick = { onDateRangeTypeChange(code) },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    item {
                        Text(
                            text = "Key Performance Indicators ($displayDateLabel)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        KpiGridSection(summary = summary)
                    }
                    item {
                        PaymentTallyCard(summary = summary)
                    }
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Stars, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Top Selling Items (Historical Snapshots)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                if (summary.topSellingItems.isEmpty()) {
                                    Text("No completed item sales recorded for this date.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    summary.topSellingItems.take(5).forEachIndexed { index, item ->
                                        TopSellingItemRow(rank = index + 1, item = item)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Text("Historical Bill Log", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    if (historyOrders.isEmpty()) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                    Text("No bills matching filters found for $displayDateLabel.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    } else {
                        items(historyOrders, key = { it.id }) { order ->
                            BillHistoryRowCard(
                                order = order,
                                onClick = { if (order.status == "PAID") selectedOrderForBillDialog = order }
                            )
                        }
                    }
                }
                1 -> {
                    item {
                        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Purchase Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("Total Purchases", style = MaterialTheme.typography.labelSmall)
                                        Text(purchaseReportSummary.totalPurchasesPaise.toRupees(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Column {
                                        Text("Total Paid", style = MaterialTheme.typography.labelSmall)
                                        Text(purchaseReportSummary.totalPaidPaise.toRupees(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFF166534))
                                    }
                                    Column {
                                        Text("Outstanding", style = MaterialTheme.typography.labelSmall)
                                        Text(purchaseReportSummary.totalOutstandingPaise.toRupees(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFF991B1B))
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Posted: ${purchaseReportSummary.postedCount} | Paid: ${purchaseReportSummary.paidCount} | Part: ${purchaseReportSummary.partiallyPaidCount} | Cancelled: ${purchaseReportSummary.cancelledCount}", style = MaterialTheme.typography.bodySmall)
                                    Text("Tax: ${purchaseReportSummary.totalTaxPaise.toRupees()} | Disc: ${purchaseReportSummary.totalDiscountPaise.toRupees()}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    item {
                        Text("Supplier Breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    if (purchaseReportSummary.bySupplier.isEmpty()) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Text("No supplier purchases recorded in this date range.", modifier = Modifier.padding(16.dp))
                            }
                        }
                    } else {
                        items(purchaseReportSummary.bySupplier.entries.toList(), key = { it.key }) { (_, stat) ->
                            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(stat.supplierName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                        Text("${stat.count} Invoices | Paid: ${stat.totalPaidPaise.toRupees()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(stat.totalPurchasesPaise.toRupees(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text("Due: ${stat.outstandingPaise.toRupees()}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF991B1B))
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        Text("Supplier Outstanding Balances & Ledger", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    if (supplierOutstandingSummaries.isEmpty()) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Text("No suppliers registered.", modifier = Modifier.padding(16.dp))
                            }
                        }
                    } else {
                        items(supplierOutstandingSummaries, key = { it.supplierId }) { sup ->
                            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(sup.supplierName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                        Text("Payable: ${sup.outstandingBalancePaise.toRupees()}", fontWeight = FontWeight.Bold, color = if (sup.outstandingBalancePaise > 0) Color(0xFF991B1B) else Color(0xFF166534))
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Total Purchases: ${sup.totalPurchasesPaise.toRupees()}", style = MaterialTheme.typography.bodySmall)
                                        Text("Total Paid: ${sup.totalPaymentsPaise.toRupees()}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (sup.unallocatedCreditsPaise > 0L) {
                                        Text("Unallocated Advance/Credit: ${sup.unallocatedCreditsPaise.toRupees()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                    Text("Last Payment: ${sup.lastPaymentDate ?: "None"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                3 -> {
                    item {
                        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Inventory Stock & Valuation Projection", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                Text("⚠️ PROVISIONAL PROJECTION: Current stock balances are cached client projections and must not be treated as authoritative until trusted backend reconciliation is deployed.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                            }
                        }
                    }
                    if (inventoryValuations.isEmpty()) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Text("No inventory items found.", modifier = Modifier.padding(16.dp))
                            }
                        }
                    } else {
                        items(inventoryValuations, key = { it.inventoryItemId }) { item ->
                            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(item.itemName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                        Text("Category: ${item.categoryName.ifBlank { "General" }} | Type: ${item.itemType}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("Stock: ${item.currentStockBaseUnits} ${item.baseUnit} (Unit Rate: ${item.weightedAvgCostPaise.toRupees()})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                        if (item.isLowStock) {
                                            Text("⚠️ Low Stock Alert", style = MaterialTheme.typography.labelSmall, color = Color(0xFFD97706), fontWeight = FontWeight.Bold)
                                        }
                                        if (item.isOutOfStock) {
                                            Text("❌ Out of Stock", style = MaterialTheme.typography.labelSmall, color = Color(0xFF991B1B), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(item.valuationPaise.toRupees(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                        Text(if (item.isEstimatedCost) "Estimated Cost" else "Verified Cost", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
                4 -> {
                    item {
                        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Recipe Consumption & Wastage Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Total Estimated Wastage (Damage/Expiry): ${consumptionReportSummary.wastagePaise.toRupees()}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color(0xFF991B1B))
                            }
                        }
                    }
                    item {
                        Text("Ingredient Consumption (from Historical Recipe Snapshots)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    if (consumptionReportSummary.totalConsumptionByItem.isEmpty()) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Text("No ingredient consumption recorded in this date range.", modifier = Modifier.padding(16.dp))
                            }
                        }
                    } else {
                        items(consumptionReportSummary.totalConsumptionByItem.entries.toList(), key = { it.key }) { (itemId, stat) ->
                            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text("Item ID / Name: $itemId", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                        Text("Consumed Base Units: ${stat.consumedBaseUnits}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("Est. Cost: ${stat.estimatedCostPaise.toRupees()}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
                5 -> {
                    item {
                        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Dashboard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Business Summary Dashboard", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    DashboardKpiBox("Gross Sales", businessDashboardSummary.grossSalesPaise.toRupees(), "${businessDashboardSummary.completedOrdersCount} Orders", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, Modifier.weight(1f))
                                    DashboardKpiBox("Purchase Totals", businessDashboardSummary.purchaseTotalsPaise.toRupees(), "Posted Invoices", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, Modifier.weight(1f))
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    DashboardKpiBox("Supplier Payable", businessDashboardSummary.supplierOutstandingPaise.toRupees(), "Outstanding Balance", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, Modifier.weight(1f))
                                    DashboardKpiBox("Inventory Valuation", businessDashboardSummary.inventoryValuationPaise.toRupees(), "${businessDashboardSummary.lowStockCount} Low Stock", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, Modifier.weight(1f))
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Estimated Cost of Goods Sold (COGS):", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(businessDashboardSummary.estimatedCogsPaise.toRupees(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text("Estimated Wastage / Damage:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(businessDashboardSummary.wastageTotalPaise.toRupees(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Estimated Gross Profit (Rev - Tax - COGS):", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                        Text(businessDashboardSummary.estimatedGrossProfitPaise.toRupees(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                }

                                Text(
                                    "Note: Gross profit is estimated based on weighted average purchase costs and ingredient consumption snapshots. Expenses such as rent, wages, and electricity are excluded.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDatePicker = false
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val selectedDateStr = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.of("UTC"))
                                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                            onDateSelected(selectedDateStr)
                        }
                    }
                ) { Text("Select Date") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (selectedOrderForBillDialog != null) {
        DigitalBillDialog(
            order = selectedOrderForBillDialog!!,
            outletConfig = outletConfig,
            onDismiss = { selectedOrderForBillDialog = null }
        )
    }
}

@Composable
fun DashboardKpiBox(title: String, value: String, subtitle: String, containerColor: Color, contentColor: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = containerColor) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = contentColor.copy(alpha = 0.8f))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = contentColor)
        }
    }
}

@Composable
fun KpiGridSection(summary: DailyReportSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard("Total Sales", summary.totalSalesPaise.toRupees(), "${summary.totalOrdersCount} Completed Bills", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, Modifier.weight(1f))
            KpiCard("Dine-In Sales", summary.dineInSalesPaise.toRupees(), "${summary.dineInOrdersCount} Orders", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, Modifier.weight(1f))
            KpiCard("Takeaway Sales", summary.takeawaySalesPaise.toRupees(), "${summary.takeawayOrdersCount} Parcels", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard("Total Tax (GST/VAT)", summary.totalTaxPaise.toRupees(), "Collected Tax", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
            KpiCard("Total Discounts", summary.totalDiscountPaise.toRupees(), "Applied Discounts", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
            KpiCard("Cancelled Orders", "${summary.cancelledOrdersCount}", "Loss: ${summary.cancelledOrdersTotalPaise.toRupees()}", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer, Modifier.weight(1f))
        }
    }
}

@Composable
fun KpiCard(title: String, value: String, subtitle: String, colorContainer: Color, colorOnContainer: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier.height(100.dp), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = colorContainer)) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, color = colorOnContainer)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colorOnContainer)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colorOnContainer.copy(alpha = 0.8f))
        }
    }
}

@Composable
fun PaymentTallyCard(summary: DailyReportSummary) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Cash vs Online Payment Tally", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text("PAID Orders Only", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                            Text("CASH COLLECTION", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Text(summary.cashCollectedPaise.toRupees(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("${summary.cashBillsCount} Cash Bills", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                    }
                }
                Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                            Text("ONLINE COLLECTION", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        Text(summary.onlineCollectedPaise.toRupees(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text("${summary.onlineBillsCount} Online Bills", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f))
                    }
                }
            }
            Text("Tally Verification: Cash (${summary.cashCollectedPaise.toRupees()}) + Online (${summary.onlineCollectedPaise.toRupees()}) = Total Collected (${summary.totalSalesPaise.toRupees()})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun TopSellingItemRow(rank: Int, item: TopSellingItem) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                    Text("#$rank", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            Column {
                Text(item.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                Text("Sold: x${item.quantity}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(item.revenuePaise.toRupees(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun BillHistoryRowCard(order: PosOrder, onClick: () -> Unit) {
    val isPaid = order.status == "PAID"
    val isCancelled = order.status == "CANCELLED"
    val timeFormatted = formatBillTimestamp(order.closedAt ?: order.createdAt)
    val labelStr = if (order.billNo.isNotBlank()) {
        order.billNo
    } else if (order.orderType == "TAKEAWAY" && order.tokenNo > 0) {
        String.format(Locale.US, "Parcel #%02d", order.tokenNo)
    } else {
        order.tableLabel.ifBlank { "Bill #${order.id.take(6).uppercase(Locale.US)}" }
    }

    Card(
        modifier = Modifier.fillMaxWidth().clickable(enabled = isPaid, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(labelStr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Surface(shape = RoundedCornerShape(4.dp), color = if (order.orderType == "DINE_IN") MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer) {
                        Text(if (order.orderType == "DINE_IN") "Dine-In" else "Takeaway", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                    if (order.tableLabel.isNotBlank() && order.orderType == "DINE_IN") {
                        Text("(${order.tableLabel})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(timeFormatted, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (order.customerName.isNotBlank()) {
                        Text("Cust: ${order.customerName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (order.items.isNotEmpty()) {
                        Text("${order.items.sumOf { it.qty }} items", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (isCancelled && order.cancelReason.isNotBlank()) {
                    Text("Reason: ${order.cancelReason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(order.totalPaise.toRupees(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (isCancelled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = when {
                            isCancelled -> MaterialTheme.colorScheme.errorContainer
                            isPaid -> Color(0xFFDCFCE7)
                            else -> Color(0xFFFEF3C7)
                        }
                    ) {
                        Text(
                            text = when {
                                isCancelled -> "CANCELLED"
                                isPaid -> "PAID"
                                else -> "OPEN"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isCancelled -> MaterialTheme.colorScheme.onErrorContainer
                                isPaid -> Color(0xFF166534)
                                else -> Color(0xFF92400E)
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (isPaid && order.paymentMode.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(4.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Text(order.paymentMode, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                }
            }
        }
    }
}

private fun formatBillTimestamp(timestamp: com.google.firebase.Timestamp?): String {
    if (timestamp == null) return "-"
    val instant = Instant.ofEpochSecond(timestamp.seconds)
    val zdt = instant.atZone(ZoneId.of("Asia/Kolkata"))
    return zdt.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.US))
}
