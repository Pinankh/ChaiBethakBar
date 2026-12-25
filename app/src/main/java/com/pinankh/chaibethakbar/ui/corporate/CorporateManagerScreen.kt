package com.pinankh.chaibethakbar.ui.corporate

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pinankh.chaibethakbar.model.*
import com.pinankh.chaibethakbar.util.toRupees
import java.time.LocalDate
import java.time.YearMonth

val StatusAvailableContainer = Color(0xFFE8F5E9)
val StatusOccupiedContainer = Color(0xFFFFF3E0)
val StatusOnAvailableContainer = Color(0xFF2E7D32)
val StatusOnOccupiedContainer = Color(0xFFEF6C00)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CorporateManagerScreen(
    viewModel: CorporateViewModel,
    onBack: () -> Unit
) {
    val customers by viewModel.corporateCustomers.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val showActiveOnly by viewModel.showActiveOnly.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<CorporateCustomer?>(null) }
    var viewingCustomerId by remember { mutableStateOf<String?>(null) }

    val selectedCustomer by viewModel.selectedCustomer.collectAsStateWithLifecycle()
    val selectedDeliveries by viewModel.selectedCustomerDeliveries.collectAsStateWithLifecycle()
    val selectedInvoices by viewModel.selectedCustomerInvoices.collectAsStateWithLifecycle()
    val selectedLedger by viewModel.selectedCustomerLedger.collectAsStateWithLifecycle()
    val selectedPayments by viewModel.selectedCustomerPayments.collectAsStateWithLifecycle()
    val selectedSchedules by viewModel.selectedCustomerSchedules.collectAsStateWithLifecycle()

    LaunchedEffect(errorMessage, successMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            viewModel.clearMessages()
        }
        successMessage?.let {
            snackbarHostState.showSnackbar(it, duration = SnackbarDuration.Short)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Corporate Customer, Schedule, Delivery & Payment Hub") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            editingCustomer = null
                            showAddEditDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Company")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Search and Filter Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Search by company name, contact, phone, email...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true
                    )

                    FilterChip(
                        selected = showActiveOnly,
                        onClick = { viewModel.setShowActiveOnly(!showActiveOnly) },
                        label = { Text(if (showActiveOnly) "Active Only" else "All Companies") },
                        leadingIcon = if (showActiveOnly) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                }
            }

            // Company Grid
            if (customers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Business, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        Text("No corporate companies found.", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Add a corporate company to begin managing schedules, deliveries, invoices, and payments.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 340.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(customers, key = { it.customerId }) { customer ->
                        CorporateCompanyCard(
                            customer = customer,
                            onViewDetails = {
                                viewingCustomerId = customer.customerId
                                viewModel.setSelectedCustomerId(customer.customerId)
                            },
                            onEdit = {
                                editingCustomer = customer
                                showAddEditDialog = true
                            },
                            onToggleActive = {
                                viewModel.toggleCustomerActive(customer.customerId, customer.isActive)
                            }
                        )
                    }
                }
            }
        }
    }

    // Add / Edit Dialog
    if (showAddEditDialog) {
        AddEditCorporateCustomerDialog(
            customerToEdit = editingCustomer,
            onDismiss = { showAddEditDialog = false },
            onSave = { customer, isEdit ->
                viewModel.saveCorporateCustomer(customer, isEdit)
                showAddEditDialog = false
            }
        )
    }

    // Company Details Dialog
    if (viewingCustomerId != null && selectedCustomer != null) {
        CorporateCustomerDetailDialog(
            customer = selectedCustomer!!,
            deliveries = selectedDeliveries,
            invoices = selectedInvoices,
            ledger = selectedLedger,
            payments = selectedPayments,
            schedules = selectedSchedules,
            viewModel = viewModel,
            onDismiss = {
                viewingCustomerId = null
                viewModel.setSelectedCustomerId("")
            },
            onEdit = {
                viewingCustomerId = null
                viewModel.setSelectedCustomerId("")
                editingCustomer = selectedCustomer
                showAddEditDialog = true
            }
        )
    }
}

@Composable
fun CorporateCompanyCard(
    customer: CorporateCustomer,
    onViewDetails: () -> Unit,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = customer.companyName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (customer.isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = if (customer.isActive) "ACTIVE" else "INACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (customer.isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (customer.contactPerson.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("Contact: ${customer.contactPerson}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (customer.phone.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("Phone: ${customer.phone}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (customer.deliveryAddress.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("Delivery: ${customer.deliveryAddress}", style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Billing Day: ${customer.billingDay} | Terms: ${customer.paymentDueDays}d",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onViewDetails) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Details")
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onToggleActive) {
                        Icon(
                            if (customer.isActive) Icons.Default.Block else Icons.Default.CheckCircle,
                            contentDescription = if (customer.isActive) "Deactivate" else "Activate",
                            tint = if (customer.isActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddEditCorporateCustomerDialog(
    customerToEdit: CorporateCustomer?,
    onDismiss: () -> Unit,
    onSave: (CorporateCustomer, Boolean) -> Unit
) {
    val isEdit = customerToEdit != null

    var companyName by remember { mutableStateOf(customerToEdit?.companyName ?: "") }
    var contactPerson by remember { mutableStateOf(customerToEdit?.contactPerson ?: "") }
    var phone by remember { mutableStateOf(customerToEdit?.phone ?: "") }
    var email by remember { mutableStateOf(customerToEdit?.email ?: "") }
    var deliveryAddress by remember { mutableStateOf(customerToEdit?.deliveryAddress ?: "") }
    var billingAddress by remember { mutableStateOf(customerToEdit?.billingAddress ?: "") }
    var gstin by remember { mutableStateOf(customerToEdit?.gstin ?: "") }
    var billingDayStr by remember { mutableStateOf(customerToEdit?.billingDay?.toString() ?: "1") }
    var paymentDueDaysStr by remember { mutableStateOf(customerToEdit?.paymentDueDays?.toString() ?: "30") }
    var creditLimitRupeesStr by remember { mutableStateOf((customerToEdit?.creditLimitPaise ?: 0L).let { if (it > 0) (it / 100.0).toString() else "" }) }
    var notes by remember { mutableStateOf(customerToEdit?.notes ?: "") }
    var isActive by remember { mutableStateOf(customerToEdit?.isActive ?: true) }

    var validationError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .width(650.dp)
                .fillMaxHeight(0.9f)
                .padding(24.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = if (isEdit) "Edit Corporate Company" else "Add Corporate Company",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                if (validationError != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = validationError!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = companyName,
                        onValueChange = { companyName = it },
                        label = { Text("Company Name *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = contactPerson,
                            onValueChange = { contactPerson = it },
                            label = { Text("Contact Person") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Mobile / Phone") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = deliveryAddress,
                        onValueChange = { deliveryAddress = it },
                        label = { Text("Delivery Address *") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = billingAddress,
                        onValueChange = { billingAddress = it },
                        label = { Text("Billing Address (Optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = gstin,
                            onValueChange = { gstin = it },
                            label = { Text("GSTIN") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = creditLimitRupeesStr,
                            onValueChange = { creditLimitRupeesStr = it },
                            label = { Text("Credit Limit (₹)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = billingDayStr,
                            onValueChange = { billingDayStr = it },
                            label = { Text("Billing Day (1-31)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = paymentDueDaysStr,
                            onValueChange = { paymentDueDaysStr = it },
                            label = { Text("Payment Due Days") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes / Special Instructions") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = isActive,
                            onCheckedChange = { isActive = it }
                        )
                        Text("Active Company")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (companyName.isBlank()) {
                                validationError = "Company name is required."
                                return@Button
                            }
                            if (deliveryAddress.isBlank()) {
                                validationError = "Delivery address is required."
                                return@Button
                            }
                            val billingDay = billingDayStr.toIntOrNull() ?: 1
                            if (billingDay !in 1..31) {
                                validationError = "Billing day must be between 1 and 31."
                                return@Button
                            }
                            val dueDays = paymentDueDaysStr.toIntOrNull() ?: 30
                            if (dueDays < 0) {
                                validationError = "Payment due days cannot be negative."
                                return@Button
                            }
                            val creditLimitRupees = creditLimitRupeesStr.toDoubleOrNull() ?: 0.0
                            if (creditLimitRupees < 0) {
                                validationError = "Credit limit cannot be negative."
                                return@Button
                            }
                            val creditLimitPaise = (creditLimitRupees * 100).toLong()

                            val customer = (customerToEdit ?: CorporateCustomer()).copy(
                                companyName = companyName.trim(),
                                contactPerson = contactPerson.trim(),
                                phone = phone.trim(),
                                email = email.trim(),
                                deliveryAddress = deliveryAddress.trim(),
                                billingAddress = billingAddress.trim().ifBlank { deliveryAddress.trim() },
                                gstin = gstin.trim(),
                                creditLimitPaise = creditLimitPaise,
                                billingDay = billingDay,
                                paymentDueDays = dueDays,
                                isActive = isActive,
                                notes = notes.trim()
                            )

                            onSave(customer, isEdit)
                        }
                    ) {
                        Text(if (isEdit) "Update Company" else "Save Company")
                    }
                }
            }
        }
    }
}

@Composable
fun CorporateCustomerDetailDialog(
    customer: CorporateCustomer,
    deliveries: List<CorporateDelivery>,
    invoices: List<CorporateInvoice>,
    ledger: List<CorporateLedgerEntry>,
    payments: List<CorporatePayment>,
    schedules: List<CorporateSchedule>,
    viewModel: CorporateViewModel,
    onDismiss: () -> Unit,
    onEdit: () -> Unit
) {
    var showScheduleDialog by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<CorporateSchedule?>(null) }

    var showDeliveryDialog by remember { mutableStateOf(false) }
    var editingDelivery by remember { mutableStateOf<CorporateDelivery?>(null) }

    var showGenerateInvoiceDialog by remember { mutableStateOf(false) }
    var viewingInvoice by remember { mutableStateOf<CorporateInvoice?>(null) }

    var showRecordPaymentDialog by remember { mutableStateOf(false) }
    var paymentToReverse by remember { mutableStateOf<CorporatePayment?>(null) }
    var reversalReason by remember { mutableStateOf("Administrative reversal") }
    var paymentToAllocateCredit by remember { mutableStateOf<CorporatePayment?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .width(850.dp)
                .fillMaxHeight(0.9f)
                .padding(24.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = customer.companyName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Customer ID: ${customer.customerId} • Invoices: ${invoices.size} • Payments: ${payments.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onEdit) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit Company")
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                }

                HorizontalDivider()

                // Content Sections (Scrollable)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // 1. Company Information Section
                    SectionHeader("Company Information")
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DetailRow("Contact Person", customer.contactPerson.ifBlank { "N/A" })
                            DetailRow("Phone / Mobile", customer.phone.ifBlank { "N/A" })
                            DetailRow("Email", customer.email.ifBlank { "N/A" })
                            DetailRow("Delivery Address", customer.deliveryAddress)
                            DetailRow("Billing Address", customer.billingAddress)
                            DetailRow("GSTIN", customer.gstin.ifBlank { "N/A" })
                            DetailRow("Credit Limit", customer.creditLimitPaise.toRupees())
                            DetailRow("Billing Day", "Day ${customer.billingDay} of month")
                            DetailRow("Payment Terms", "${customer.paymentDueDays} Days")
                            DetailRow("Status", if (customer.isActive) "Active" else "Inactive (Historical records preserved)")
                            if (customer.notes.isNotBlank()) {
                                DetailRow("Notes", customer.notes)
                            }
                        }
                    }

                    // 2. Delivery Schedules Section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader("Delivery Schedules (${schedules.size})")
                        Button(
                            onClick = {
                                editingSchedule = null
                                showScheduleDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Schedule")
                        }
                    }

                    if (schedules.isEmpty()) {
                        Text("No delivery schedules configured yet. Add a recurring schedule to define delivery slots and planned product quantities.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            for (sched in schedules) {
                                ScheduleCard(
                                    schedule = sched,
                                    onEdit = {
                                        editingSchedule = sched
                                        showScheduleDialog = true
                                    },
                                    onToggleActive = {
                                        viewModel.toggleScheduleActive(sched.scheduleId, sched.isActive)
                                    }
                                )
                            }
                        }
                    }

                    // 3. Delivery History & Actual Recording Section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader("Deliveries & Actual Recording (${deliveries.size})")
                        Button(
                            onClick = {
                                editingDelivery = null
                                showDeliveryDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Record Delivery")
                        }
                    }

                    if (deliveries.isEmpty()) {
                        Text("No delivery records found. Record a delivery from an active schedule or create an unscheduled delivery.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            for (delivery in deliveries) {
                                DeliveryCard(
                                    delivery = delivery,
                                    onEditDraft = {
                                        editingDelivery = delivery
                                        showDeliveryDialog = true
                                    },
                                    onConfirm = {
                                        viewModel.confirmCorporateDelivery(delivery.deliveryId)
                                    }
                                )
                            }
                        }
                    }

                    // 4. Monthly Invoices Section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader("Monthly Invoices (${invoices.size})")
                        Button(
                            onClick = { showGenerateInvoiceDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Generate Invoice")
                        }
                    }

                    if (invoices.isEmpty()) {
                        Text("No invoices generated yet. Generate a monthly invoice to summarize confirmed deliveries.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            for (invoice in invoices) {
                                InvoiceCard(
                                    invoice = invoice,
                                    onViewDetails = { viewingInvoice = invoice },
                                    onFinalize = { viewModel.finalizeInvoice(invoice.invoiceId) }
                                )
                            }
                        }
                    }

                    // 5. Payments & Collection Section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader("Corporate Payments & Collection (${payments.size})")
                        Button(
                            onClick = { showRecordPaymentDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Record Payment")
                        }
                    }

                    if (payments.isEmpty()) {
                        Text("No payment records found. Record a payment received from this corporate customer.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            for (payment in payments) {
                                PaymentCard(
                                    payment = payment,
                                    onReverseClick = {
                                        paymentToReverse = payment
                                        reversalReason = "Administrative reversal"
                                    },
                                    onAllocateClick = {
                                        paymentToAllocateCredit = payment
                                    }
                                )
                            }
                        }
                    }

                    // 6. Account Ledger Section
                    SectionHeader("Account Ledger (${ledger.size})")
                    if (ledger.isEmpty()) {
                        Text("No ledger entries found.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (entry in ledger) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("${entry.entryDate} • ${entry.entryType}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                            if (entry.notes.isNotBlank()) {
                                                Text(entry.notes, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            val amountText = if (entry.debitPaise > 0) "+${entry.debitPaise.toRupees()}" else "-${entry.creditPaise.toRupees()}"
                                            Text(amountText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                            Text("Balance: ${entry.runningBalancePaise.toRupees()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showScheduleDialog) {
        AddEditCorporateScheduleDialog(
            customer = customer,
            scheduleToEdit = editingSchedule,
            viewModel = viewModel,
            onDismiss = { showScheduleDialog = false },
            onSave = { schedule, isEdit ->
                viewModel.saveCorporateSchedule(schedule, isEdit)
                showScheduleDialog = false
            }
        )
    }

    if (showDeliveryDialog) {
        AddEditCorporateDeliveryDialog(
            customer = customer,
            deliveryToEdit = editingDelivery,
            schedules = schedules,
            viewModel = viewModel,
            onDismiss = { showDeliveryDialog = false },
            onSave = { delivery, isEdit ->
                viewModel.saveCorporateDelivery(delivery, isEdit)
                showDeliveryDialog = false
            }
        )
    }

    if (showGenerateInvoiceDialog) {
        GenerateMonthlyInvoiceDialog(
            customer = customer,
            viewModel = viewModel,
            onDismiss = { showGenerateInvoiceDialog = false },
            onGenerated = { showGenerateInvoiceDialog = false }
        )
    }

    if (showRecordPaymentDialog) {
        RecordPaymentDialog(
            customer = customer,
            invoices = invoices.filter { it.status == "FINALIZED" && it.paymentStatus != "PAID" },
            viewModel = viewModel,
            onDismiss = { showRecordPaymentDialog = false },
            onRecorded = { showRecordPaymentDialog = false }
        )
    }

    if (viewingInvoice != null) {
        InvoiceDetailDialog(
            invoice = viewingInvoice!!,
            customer = customer,
            onDismiss = { viewingInvoice = null }
        )
    }

    if (paymentToReverse != null) {
        val p = paymentToReverse!!
        AlertDialog(
            onDismissRequest = { paymentToReverse = null },
            title = { Text("Confirm Payment Reversal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Are you sure you want to reverse payment of ${p.amountPaise.toRupees()} dated ${p.paymentDate}? This will restore invoice balances.")
                    OutlinedTextField(
                        value = reversalReason,
                        onValueChange = { reversalReason = it },
                        label = { Text("Reversal Reason") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.reversePayment(p.paymentId, reversalReason)
                        paymentToReverse = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Reverse Payment")
                }
            },
            dismissButton = {
                TextButton(onClick = { paymentToReverse = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (paymentToAllocateCredit != null) {
        val p = paymentToAllocateCredit!!
        val unpaidInvoices = invoices.filter { it.status == "FINALIZED" && it.paymentStatus != "PAID" }
        var selectedInvId by remember { mutableStateOf(unpaidInvoices.firstOrNull()?.invoiceId ?: "") }
        var allocAmountRupeesStr by remember { mutableStateOf("") }
        var allocError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { paymentToAllocateCredit = null },
            title = { Text("Allocate Credit to Invoice") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Available Credit: ${p.unallocatedCreditPaise.toRupees()}", fontWeight = FontWeight.Bold)
                    if (unpaidInvoices.isEmpty()) {
                        Text("No unpaid finalized invoices available for allocation.", color = MaterialTheme.colorScheme.error)
                    } else {
                        Text("Select Invoice:")
                        for (inv in unpaidInvoices) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedInvId = inv.invoiceId }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = (selectedInvId == inv.invoiceId), onClick = { selectedInvId = inv.invoiceId })
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("#${inv.invoiceNo} (Outstanding: ${(inv.totalPaise - inv.paidAmountPaise).toRupees()})")
                            }
                        }
                        OutlinedTextField(
                            value = allocAmountRupeesStr,
                            onValueChange = { allocAmountRupeesStr = it; allocError = null },
                            label = { Text("Allocation Amount (₹)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (allocError != null) {
                            Text(allocError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                if (unpaidInvoices.isNotEmpty()) {
                    Button(
                        onClick = {
                            val r = allocAmountRupeesStr.toDoubleOrNull() ?: 0.0
                            val paise = (r * 100).toLong()
                            val selectedInv = unpaidInvoices.find { it.invoiceId == selectedInvId }
                            val avail = p.unallocatedCreditPaise
                            val outstanding = if (selectedInv != null) selectedInv.totalPaise - selectedInv.paidAmountPaise else 0L

                            if (selectedInv == null) {
                                allocError = "Please select an invoice."
                            } else if (paise <= 0L) {
                                allocError = "Amount must be greater than zero."
                            } else if (paise > avail) {
                                allocError = "Exceeds available credit (${avail.toRupees()})."
                            } else if (paise > outstanding) {
                                allocError = "Exceeds invoice outstanding balance (${outstanding.toRupees()})."
                            } else {
                                viewModel.allocateCredit(customer.customerId, selectedInv.invoiceId, paise, p.paymentId)
                                paymentToAllocateCredit = null
                            }
                        }
                    ) {
                        Text("Confirm Allocation")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { paymentToAllocateCredit = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun ScheduleCard(
    schedule: CorporateSchedule,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = schedule.scheduleName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (schedule.isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = if (schedule.isActive) "ACTIVE" else "INACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (schedule.isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = "Weekdays: ${schedule.selectedWeekdays.joinToString(", ")} | Effective: ${schedule.effectiveFromDate.ifBlank { "Immediate" }} to ${schedule.effectiveToDate.ifBlank { "Ongoing" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val slotsToDisplay = if (schedule.slots.isNotEmpty()) {
                schedule.slots
            } else if (schedule.items.isNotEmpty()) {
                listOf(DeliverySlot(slotName = "Default Slot", plannedTime = schedule.deliveryTimeSlot, items = schedule.items))
            } else emptyList()

            for (slot in slotsToDisplay) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                            Text("${slot.slotName} at ${slot.plannedTime}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        for (item in slot.items) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 22.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("• ${item.menuItemNameSnapshot}", style = MaterialTheme.typography.bodySmall)
                                Text("Qty: ${item.scheduledQty} (${item.unitPricePaise.toRupees()} ea)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit Schedule")
                }
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(onClick = onToggleActive) {
                    Text(if (schedule.isActive) "Deactivate" else "Activate")
                }
            }
        }
    }
}

@Composable
fun DeliveryCard(
    delivery: CorporateDelivery,
    onEditDraft: () -> Unit,
    onConfirm: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Delivery Date: ${delivery.deliveryDate} (${delivery.deliveryTimeSlot})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (delivery.slotNameSnapshot.isNotBlank()) {
                        Text("Slot: ${delivery.slotNameSnapshot}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (delivery.status == "CONFIRMED") StatusAvailableContainer else StatusOccupiedContainer
                ) {
                    Text(
                        text = delivery.status,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (delivery.status == "CONFIRMED") StatusOnAvailableContainer else StatusOnOccupiedContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            for (item in delivery.items) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("• ${item.menuItemNameSnapshot}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text("Plan: ${item.plannedQty} | Actual: ${item.deliveredQty}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(item.totalPaise.toRupees(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total: ${delivery.totalPaise.toRupees()} • Inventory Deducted: ${if (delivery.inventoryDeducted) "Yes" else "No"}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (delivery.status == "DRAFT") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onEditDraft) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit Draft")
                        }
                        Button(
                            onClick = onConfirm,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Confirm Delivery")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InvoiceCard(
    invoice: CorporateInvoice,
    onViewDetails: () -> Unit,
    onFinalize: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Invoice #${invoice.invoiceNo}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Billing Month: ${invoice.billingMonth} (${invoice.startDate} to ${invoice.endDate})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (invoice.status == "FINALIZED") StatusAvailableContainer else StatusOccupiedContainer
                ) {
                    Text(
                        text = invoice.status,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (invoice.status == "FINALIZED") StatusOnAvailableContainer else StatusOnOccupiedContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Deliveries: ${invoice.deliveryIds.size} | Paid: ${invoice.paidAmountPaise.toRupees()} | Status: ${invoice.paymentStatus}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = invoice.totalPaise.toRupees(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onViewDetails) {
                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("View Details")
                }
                if (invoice.status == "DRAFT") {
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onFinalize,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Finalize Invoice")
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentCard(
    payment: CorporatePayment,
    onReverseClick: (() -> Unit)? = null,
    onAllocateClick: (() -> Unit)? = null
) {
    val isReversed = payment.status == "REVERSED"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isReversed)
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)
            else
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Payment Date: ${payment.paymentDate} (${payment.paymentMode})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (isReversed) {
                        Surface(
                            color = MaterialTheme.colorScheme.error,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "REVERSED",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onError,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Text(
                    text = payment.amountPaise.toRupees(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isReversed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }

            if (payment.referenceNumber.isNotBlank()) {
                Text("Ref / Cheque: ${payment.referenceNumber}", style = MaterialTheme.typography.bodySmall)
            }

            Text(
                text = "Allocated Invoices: ${payment.allocatedInvoiceIds.size} | Unallocated Credit: ${payment.unallocatedCreditPaise.toRupees()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (payment.notes.isNotBlank()) {
                Text("Notes: ${payment.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (!isReversed) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (payment.unallocatedCreditPaise > 0L && onAllocateClick != null) {
                        TextButton(onClick = onAllocateClick) {
                            Icon(Icons.Default.AddCard, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Allocate Credit")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    if (onReverseClick != null) {
                        OutlinedButton(
                            onClick = onReverseClick,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Default.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reverse Payment")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentDialog(
    customer: CorporateCustomer,
    invoices: List<CorporateInvoice>,
    viewModel: CorporateViewModel,
    onDismiss: () -> Unit,
    onRecorded: () -> Unit
) {
    var paymentDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var amountRupeesStr by remember { mutableStateOf("") }
    var paymentMode by remember { mutableStateOf("CASH") }
    var referenceNumber by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val allocationsMap = remember { mutableStateMapOf<String, String>() }
    var validationError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.width(700.dp).fillMaxHeight(0.9f).padding(24.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Record Corporate Payment", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Customer: ${customer.companyName}", style = MaterialTheme.typography.bodyMedium)

                if (validationError != null) {
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.errorContainer) {
                        Text(validationError!!, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                    }
                }

                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = amountRupeesStr,
                            onValueChange = { amountRupeesStr = it },
                            label = { Text("Amount Received (₹) *") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = paymentDate,
                            onValueChange = { paymentDate = it },
                            label = { Text("Payment Date (YYYY-MM-DD)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        var expandedMode by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(expanded = expandedMode, onExpandedChange = { expandedMode = it }, modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = paymentMode,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Payment Mode") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedMode) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(expanded = expandedMode, onDismissRequest = { expandedMode = false }) {
                                DropdownMenuItem(text = { Text("CASH") }, onClick = { paymentMode = "CASH"; expandedMode = false })
                                DropdownMenuItem(text = { Text("ONLINE") }, onClick = { paymentMode = "ONLINE"; expandedMode = false })
                            }
                        }

                        OutlinedTextField(
                            value = referenceNumber,
                            onValueChange = { referenceNumber = it },
                            label = { Text("Txn / Ref Number (Optional)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (Optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider()

                    Text("Invoice Allocations (Optional)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                    if (invoices.isEmpty()) {
                        Text("No unpaid finalized invoices found. Payment will be stored as unallocated customer credit.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        for (inv in invoices) {
                            val outstanding = inv.totalPaise - inv.paidAmountPaise
                            val allocStr = allocationsMap[inv.invoiceId] ?: ""
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Invoice #${inv.invoiceNo} (${inv.billingMonth})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                        Text("Outstanding: ${outstanding.toRupees()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }

                                    OutlinedTextField(
                                        value = allocStr,
                                        onValueChange = { allocationsMap[inv.invoiceId] = it },
                                        label = { Text("Allocate (₹)") },
                                        modifier = Modifier.width(130.dp),
                                        singleLine = true
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val amtRupees = amountRupeesStr.toDoubleOrNull() ?: 0.0
                            if (amtRupees <= 0.0) {
                                validationError = "Payment amount must be greater than zero."
                                return@Button
                            }
                            val amountPaise = (amtRupees * 100).toLong()

                            val allocations = mutableListOf<CorporatePaymentAllocation>()
                            var totalAllocatedPaise = 0L

                            for ((invId, allocStr) in allocationsMap) {
                                val allocRupees = allocStr.toDoubleOrNull() ?: 0.0
                                if (allocRupees > 0.0) {
                                    val allocPaise = (allocRupees * 100).toLong()
                                    val inv = invoices.find { it.invoiceId == invId }
                                    if (inv != null) {
                                        val outstanding = inv.totalPaise - inv.paidAmountPaise
                                        if (allocPaise > outstanding) {
                                            validationError = "Allocation for Invoice #${inv.invoiceNo} exceeds outstanding balance."
                                            return@Button
                                        }
                                    }
                                    totalAllocatedPaise += allocPaise
                                    allocations.add(
                                        CorporatePaymentAllocation(
                                            invoiceId = invId,
                                            invoiceNo = invoices.find { it.invoiceId == invId }?.invoiceNo ?: "",
                                            allocatedPaise = allocPaise,
                                            allocationDate = paymentDate.ifBlank { LocalDate.now().toString() }
                                        )
                                    )
                                }
                            }

                            if (totalAllocatedPaise > amountPaise) {
                                validationError = "Total allocated amount cannot exceed received payment amount."
                                return@Button
                            }

                            val payment = CorporatePayment(
                                customerId = customer.customerId,
                                customerNameSnapshot = customer.companyName,
                                amountPaise = amountPaise,
                                paymentMode = paymentMode,
                                paymentDate = paymentDate.ifBlank { LocalDate.now().toString() },
                                referenceNumber = referenceNumber.trim(),
                                notes = notes.trim()
                            )

                            val idempotencyKey = java.util.UUID.randomUUID().toString()
                            viewModel.recordPayment(payment, allocations, idempotencyKey)
                            onRecorded()
                        }
                    ) {
                        Text("Confirm Payment")
                    }
                }
            }
        }
    }
}

@Composable
fun GenerateMonthlyInvoiceDialog(
    customer: CorporateCustomer,
    viewModel: CorporateViewModel,
    onDismiss: () -> Unit,
    onGenerated: () -> Unit
) {
    var billingMonth by remember { mutableStateOf(YearMonth.now().toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.width(450.dp).padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Generate Monthly Invoice", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Company: ${customer.companyName}", style = MaterialTheme.typography.bodyMedium)

                if (error != null) {
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.errorContainer) {
                        Text(error!!, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                    }
                }

                OutlinedTextField(
                    value = billingMonth,
                    onValueChange = { billingMonth = it },
                    label = { Text("Billing Month (YYYY-MM)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (billingMonth.isBlank() || !billingMonth.matches(Regex("^\\d{4}-\\d{2}$"))) {
                                error = "Billing month must be in YYYY-MM format."
                                return@Button
                            }
                            viewModel.generateMonthlyInvoice(customer.customerId, billingMonth.trim())
                            onGenerated()
                        }
                    ) {
                        Text("Generate")
                    }
                }
            }
        }
    }
}

@Composable
fun InvoiceDetailDialog(
    invoice: CorporateInvoice,
    customer: CorporateCustomer,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.width(750.dp).fillMaxHeight(0.85f).padding(24.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Invoice #${invoice.invoiceNo}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("Billing Period: ${invoice.billingMonth} (${invoice.startDate} to ${invoice.endDate})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                HorizontalDivider()

                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SectionHeader("Customer & Billing Details")
                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            DetailRow("Company Name", customer.companyName)
                            DetailRow("Billing Address", customer.billingAddress)
                            DetailRow("GSTIN", customer.gstin.ifBlank { "N/A" })
                            DetailRow("Status", invoice.status)
                            DetailRow("Payment Status", invoice.paymentStatus)
                            DetailRow("Paid Amount", invoice.paidAmountPaise.toRupees())
                            DetailRow("Source Deliveries Count", invoice.deliveryIds.size.toString())
                        }
                    }

                    SectionHeader("Itemized Delivery Lines (${invoice.lines.size})")
                    for (line in invoice.lines) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${line.menuItemNameSnapshot} (${line.deliveryDate})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                    Text("Qty: ${line.qty} × ${line.unitPricePaise.toRupees()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(line.totalPaise.toRupees(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    HorizontalDivider()

                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Subtotal: ${invoice.subtotalPaise.toRupees()}", style = MaterialTheme.typography.bodyMedium)
                        Text("Tax: ${invoice.taxPaise.toRupees()}", style = MaterialTheme.typography.bodyMedium)
                        Text("Grand Total: ${invoice.totalPaise.toRupees()}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditCorporateScheduleDialog(
    customer: CorporateCustomer,
    scheduleToEdit: CorporateSchedule?,
    viewModel: CorporateViewModel,
    onDismiss: () -> Unit,
    onSave: (CorporateSchedule, Boolean) -> Unit
) {
    val isEdit = scheduleToEdit != null

    var scheduleName by remember { mutableStateOf(scheduleToEdit?.scheduleName ?: "") }
    var effectiveFromDate by remember { mutableStateOf(scheduleToEdit?.effectiveFromDate.takeIf { !it.isNullOrBlank() } ?: LocalDate.now().toString()) }
    var effectiveToDate by remember { mutableStateOf(scheduleToEdit?.effectiveToDate ?: "") }

    val allWeekdays = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
    val selectedWeekdays = remember {
        mutableStateListOf<String>().apply {
            addAll(scheduleToEdit?.selectedWeekdays ?: allWeekdays)
        }
    }

    val initialSlots = if (scheduleToEdit?.slots?.isNotEmpty() == true) {
        scheduleToEdit.slots
    } else if (scheduleToEdit?.items?.isNotEmpty() == true) {
        listOf(DeliverySlot(slotId = java.util.UUID.randomUUID().toString(), slotName = "Morning Slot", plannedTime = scheduleToEdit.deliveryTimeSlot, items = scheduleToEdit.items))
    } else {
        listOf(DeliverySlot(slotId = java.util.UUID.randomUUID().toString(), slotName = "Morning Slot", plannedTime = "08:30", items = emptyList()))
    }

    val slots = remember { mutableStateListOf<DeliverySlot>().apply { addAll(initialSlots) } }

    var activeMenuItems by remember { mutableStateOf<List<MenuItem>>(emptyList()) }
    var isLoadingMenu by remember { mutableStateOf(true) }

    var activeSlotIdForAddingItem by remember { mutableStateOf<String?>(null) }
    var selectedMenuItemId by remember { mutableStateOf("") }
    var plannedQtyStr by remember { mutableStateOf("10") }

    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        isLoadingMenu = true
        activeMenuItems = viewModel.loadActiveMenuItems()
        if (selectedMenuItemId.isBlank() && activeMenuItems.isNotEmpty()) {
            selectedMenuItemId = activeMenuItems.first().id
        }
        isLoadingMenu = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .width(750.dp)
                .fillMaxHeight(0.92f)
                .padding(24.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = if (isEdit) "Edit Delivery Schedule" else "Create Delivery Schedule",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                if (validationError != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = validationError!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = scheduleName,
                        onValueChange = { scheduleName = it },
                        label = { Text("Schedule Name * (e.g. Daily Office Tea)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = effectiveFromDate,
                            onValueChange = { effectiveFromDate = it },
                            label = { Text("Effective From (YYYY-MM-DD)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = effectiveToDate,
                            onValueChange = { effectiveToDate = it },
                            label = { Text("Effective To (Optional)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Active Weekdays *", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (day in allWeekdays) {
                                val isSelected = selectedWeekdays.contains(day)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        if (isSelected) {
                                            if (selectedWeekdays.size > 1) selectedWeekdays.remove(day)
                                        } else {
                                            selectedWeekdays.add(day)
                                        }
                                    },
                                    label = { Text(day) }
                                )
                            }
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Delivery Slots per Day *", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Button(
                            onClick = {
                                val newSlotId = java.util.UUID.randomUUID().toString()
                                slots.add(DeliverySlot(slotId = newSlotId, slotName = "Slot ${slots.size + 1}", plannedTime = "16:00", items = emptyList()))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Slot")
                        }
                    }

                    if (slots.isEmpty()) {
                        Text("At least one delivery slot is required.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    for ((slotIndex, slot) in slots.withIndex()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = slot.slotName,
                                        onValueChange = { newName ->
                                            slots[slotIndex] = slot.copy(slotName = newName)
                                        },
                                        label = { Text("Slot Name") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = slot.plannedTime,
                                        onValueChange = { newTime ->
                                            slots[slotIndex] = slot.copy(plannedTime = newTime)
                                        },
                                        label = { Text("Time (e.g. 10:00)") },
                                        modifier = Modifier.width(140.dp),
                                        singleLine = true
                                    )
                                    if (slots.size > 1) {
                                        IconButton(onClick = { slots.removeAt(slotIndex) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Remove Slot", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }

                                Text("Products & Planned Quantities:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)

                                if (slot.items.isEmpty()) {
                                    Text("No products added to this slot yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    for ((itemIndex, item) in slot.items.withIndex()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(start = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("• ${item.menuItemNameSnapshot} (${item.unitPricePaise.toRupees()})", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                            Text("Qty: ${item.scheduledQty}", modifier = Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                            IconButton(onClick = {
                                                val updatedItems = slot.items.toMutableList().apply { removeAt(itemIndex) }
                                                slots[slotIndex] = slot.copy(items = updatedItems)
                                            }) {
                                                Icon(Icons.Default.Close, contentDescription = "Remove item", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }

                                TextButton(
                                    onClick = { activeSlotIdForAddingItem = slot.slotId }
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add Product to ${slot.slotName}")
                                }

                                if (activeSlotIdForAddingItem == slot.slotId) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (isLoadingMenu) {
                                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                            } else if (activeMenuItems.isEmpty()) {
                                                Text("No active menu items available in catalog.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                            } else {
                                                var expandedMenu by remember { mutableStateOf(false) }
                                                val selectedMenuItem = activeMenuItems.find { it.id == selectedMenuItemId } ?: activeMenuItems.first()

                                                ExposedDropdownMenuBox(
                                                    expanded = expandedMenu,
                                                    onExpandedChange = { expandedMenu = it }
                                                ) {
                                                    OutlinedTextField(
                                                        value = "${selectedMenuItem.name} (${selectedMenuItem.pricePaise.toRupees()})",
                                                        onValueChange = {},
                                                        readOnly = true,
                                                        label = { Text("Select Product") },
                                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedMenu) },
                                                        modifier = Modifier.fillMaxWidth().menuAnchor()
                                                    )
                                                    ExposedDropdownMenu(
                                                        expanded = expandedMenu,
                                                        onDismissRequest = { expandedMenu = false }
                                                    ) {
                                                        for (mi in activeMenuItems) {
                                                            DropdownMenuItem(
                                                                text = { Text("${mi.name} — ${mi.pricePaise.toRupees()}") },
                                                                onClick = {
                                                                    selectedMenuItemId = mi.id
                                                                    expandedMenu = false
                                                                }
                                                            )
                                                        }
                                                    }
                                                }

                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    OutlinedTextField(
                                                        value = plannedQtyStr,
                                                        onValueChange = { plannedQtyStr = it },
                                                        label = { Text("Planned Qty") },
                                                        modifier = Modifier.weight(1f),
                                                        singleLine = true
                                                    )
                                                    Button(
                                                        onClick = {
                                                            val qty = plannedQtyStr.toIntOrNull() ?: 0
                                                            if (qty <= 0) {
                                                                validationError = "Planned quantity must be greater than zero."
                                                                return@Button
                                                            }
                                                            val mi = activeMenuItems.find { it.id == selectedMenuItemId } ?: return@Button
                                                            val newItem = CorporateScheduleItem(
                                                                menuItemId = mi.id,
                                                                menuItemNameSnapshot = mi.name,
                                                                scheduledQty = qty,
                                                                unitPricePaise = mi.pricePaise
                                                            )
                                                            val updatedItems = slot.items + newItem
                                                            slots[slotIndex] = slot.copy(items = updatedItems)
                                                            activeSlotIdForAddingItem = null
                                                            validationError = null
                                                        }
                                                    ) {
                                                        Text("Confirm Add")
                                                    }
                                                    TextButton(onClick = { activeSlotIdForAddingItem = null }) {
                                                        Text("Cancel")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (scheduleName.isBlank()) {
                                validationError = "Schedule name cannot be blank."
                                return@Button
                            }
                            if (selectedWeekdays.isEmpty()) {
                                validationError = "At least one weekday must be selected."
                                return@Button
                            }
                            if (slots.isEmpty()) {
                                validationError = "At least one delivery slot is required."
                                return@Button
                            }
                            val slotNames = mutableSetOf<String>()
                            for (slot in slots) {
                                if (slot.slotName.isBlank()) {
                                    validationError = "Delivery slot name cannot be blank."
                                    return@Button
                                }
                                if (!slotNames.add(slot.slotName.trim().lowercase())) {
                                    validationError = "Duplicate delivery slot name '${slot.slotName}' is not allowed."
                                    return@Button
                                }
                                if (slot.plannedTime.isBlank()) {
                                    validationError = "Delivery time is required for slot '${slot.slotName}'."
                                    return@Button
                                }
                                if (slot.items.isEmpty()) {
                                    validationError = "At least one product is required in slot '${slot.slotName}'."
                                    return@Button
                                }
                                for (item in slot.items) {
                                    if (item.scheduledQty <= 0) {
                                        validationError = "Planned quantity must be positive for '${item.menuItemNameSnapshot}'."
                                        return@Button
                                    }
                                }
                            }
                            if (effectiveFromDate.isNotBlank() && effectiveToDate.isNotBlank()) {
                                if (effectiveToDate < effectiveFromDate) {
                                    validationError = "Effective end date cannot precede effective start date."
                                    return@Button
                                }
                            }

                            val schedule = (scheduleToEdit ?: CorporateSchedule()).copy(
                                customerId = customer.customerId,
                                scheduleName = scheduleName.trim(),
                                frequency = "WEEKLY",
                                selectedWeekdays = selectedWeekdays.toList(),
                                slots = slots.toList(),
                                deliveryTimeSlot = slots.firstOrNull()?.plannedTime ?: "08:00",
                                items = slots.firstOrNull()?.items ?: emptyList(),
                                isActive = scheduleToEdit?.isActive ?: true,
                                effectiveFromDate = effectiveFromDate.trim(),
                                effectiveToDate = effectiveToDate.trim()
                            )

                            onSave(schedule, isEdit)
                        }
                    ) {
                        Text(if (isEdit) "Update Schedule" else "Create Schedule")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditCorporateDeliveryDialog(
    customer: CorporateCustomer,
    deliveryToEdit: CorporateDelivery?,
    schedules: List<CorporateSchedule>,
    viewModel: CorporateViewModel,
    onDismiss: () -> Unit,
    onSave: (CorporateDelivery, Boolean) -> Unit
) {
    val isEdit = deliveryToEdit != null

    var deliveryDate by remember { mutableStateOf(deliveryToEdit?.deliveryDate.takeIf { !it.isNullOrBlank() } ?: LocalDate.now().toString()) }
    var selectedScheduleId by remember { mutableStateOf(deliveryToEdit?.scheduleId ?: "") }
    var selectedSlotId by remember { mutableStateOf(deliveryToEdit?.slotId ?: "") }

    val items = remember {
        mutableStateListOf<CorporateDeliveryItem>().apply {
            if (deliveryToEdit != null) {
                addAll(deliveryToEdit.items)
            }
        }
    }

    var activeMenuItems by remember { mutableStateOf<List<MenuItem>>(emptyList()) }
    var isLoadingMenu by remember { mutableStateOf(true) }

    var showAddItemDropdown by remember { mutableStateOf(false) }
    var selectedMenuItemId by remember { mutableStateOf("") }
    var extraQtyStr by remember { mutableStateOf("10") }

    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        isLoadingMenu = true
        activeMenuItems = viewModel.loadActiveMenuItems()
        if (selectedMenuItemId.isBlank() && activeMenuItems.isNotEmpty()) {
            selectedMenuItemId = activeMenuItems.first().id
        }
        isLoadingMenu = false
    }

    LaunchedEffect(selectedScheduleId, selectedSlotId) {
        if (!isEdit && selectedScheduleId.isNotBlank() && selectedSlotId.isNotBlank()) {
            val sched = schedules.find { it.scheduleId == selectedScheduleId }
            val slot = sched?.slots?.find { it.slotId == selectedSlotId }
            if (slot != null) {
                items.clear()
                for (schItem in slot.items) {
                    items.add(
                        CorporateDeliveryItem(
                            menuItemId = schItem.menuItemId,
                            menuItemNameSnapshot = schItem.menuItemNameSnapshot,
                            plannedQty = schItem.scheduledQty,
                            deliveredQty = schItem.scheduledQty,
                            unitPricePaise = schItem.unitPricePaise,
                            totalPaise = schItem.scheduledQty * schItem.unitPricePaise
                        )
                    )
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .width(800.dp)
                .fillMaxHeight(0.92f)
                .padding(24.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = if (isEdit) "Edit Delivery Draft" else "Record Corporate Delivery",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                if (validationError != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = validationError!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = deliveryDate,
                        onValueChange = { deliveryDate = it },
                        label = { Text("Delivery Date * (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    if (!isEdit && schedules.isNotEmpty()) {
                        var expandedSched by remember { mutableStateOf(false) }
                        val activeSched = schedules.find { it.scheduleId == selectedScheduleId }

                        ExposedDropdownMenuBox(
                            expanded = expandedSched,
                            onExpandedChange = { expandedSched = it }
                        ) {
                            OutlinedTextField(
                                value = activeSched?.scheduleName ?: "Select Schedule (Optional Prefill)",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Pre-fill from Schedule") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedSched) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = expandedSched,
                                onDismissRequest = { expandedSched = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("None (Unscheduled / Custom Delivery)") },
                                    onClick = {
                                        selectedScheduleId = ""
                                        selectedSlotId = ""
                                        expandedSched = false
                                    }
                                )
                                for (s in schedules.filter { it.isActive }) {
                                    DropdownMenuItem(
                                        text = { Text(s.scheduleName) },
                                        onClick = {
                                            selectedScheduleId = s.scheduleId
                                            selectedSlotId = s.slots.firstOrNull()?.slotId ?: ""
                                            expandedSched = false
                                        }
                                    )
                                }
                            }
                        }

                        if (selectedScheduleId.isNotBlank()) {
                            val sched = schedules.find { it.scheduleId == selectedScheduleId }
                            val slots = sched?.slots ?: emptyList()
                            if (slots.isNotEmpty()) {
                                var expandedSlot by remember { mutableStateOf(false) }
                                val activeSlot = slots.find { it.slotId == selectedSlotId } ?: slots.first()

                                ExposedDropdownMenuBox(
                                    expanded = expandedSlot,
                                    onExpandedChange = { expandedSlot = it }
                                ) {
                                    OutlinedTextField(
                                        value = "${activeSlot.slotName} (${activeSlot.plannedTime})",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Delivery Slot") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedSlot) },
                                        modifier = Modifier.fillMaxWidth().menuAnchor()
                                    )
                                    ExposedDropdownMenu(
                                        expanded = expandedSlot,
                                        onDismissRequest = { expandedSlot = false }
                                    ) {
                                        for (slot in slots) {
                                            DropdownMenuItem(
                                                text = { Text("${slot.slotName} (${slot.plannedTime})") },
                                                onClick = {
                                                    selectedSlotId = slot.slotId
                                                    expandedSlot = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Delivery Line Items (Planned vs Actual)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Button(
                            onClick = { showAddItemDropdown = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Product")
                        }
                    }

                    if (showAddItemDropdown) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Add Product from Catalog", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                var expandedCatalog by remember { mutableStateOf(false) }
                                val catalogItem = activeMenuItems.find { it.id == selectedMenuItemId } ?: activeMenuItems.firstOrNull()

                                if (activeMenuItems.isEmpty()) {
                                    Text("No active catalog items found.", color = MaterialTheme.colorScheme.error)
                                } else {
                                    ExposedDropdownMenuBox(
                                        expanded = expandedCatalog,
                                        onExpandedChange = { expandedCatalog = it }
                                    ) {
                                        OutlinedTextField(
                                            value = catalogItem?.let { "${it.name} — ${it.pricePaise.toRupees()}" } ?: "Select Product",
                                            onValueChange = {},
                                            readOnly = true,
                                            label = { Text("Product") },
                                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedCatalog) },
                                            modifier = Modifier.fillMaxWidth().menuAnchor()
                                        )
                                        ExposedDropdownMenu(
                                            expanded = expandedCatalog,
                                            onDismissRequest = { expandedCatalog = false }
                                        ) {
                                            for (mi in activeMenuItems) {
                                                DropdownMenuItem(
                                                    text = { Text("${mi.name} — ${mi.pricePaise.toRupees()}") },
                                                    onClick = {
                                                        selectedMenuItemId = mi.id
                                                        expandedCatalog = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = extraQtyStr,
                                            onValueChange = { extraQtyStr = it },
                                            label = { Text("Delivered Qty") },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true
                                        )
                                        Button(
                                            onClick = {
                                                val qty = extraQtyStr.toIntOrNull() ?: 0
                                                if (qty <= 0) {
                                                    validationError = "Delivered quantity must be greater than zero."
                                                    return@Button
                                                }
                                                val mi = activeMenuItems.find { it.id == selectedMenuItemId } ?: return@Button
                                                items.add(
                                                    CorporateDeliveryItem(
                                                        menuItemId = mi.id,
                                                        menuItemNameSnapshot = mi.name,
                                                        plannedQty = 0,
                                                        deliveredQty = qty,
                                                        unitPricePaise = mi.pricePaise,
                                                        totalPaise = qty * mi.pricePaise
                                                    )
                                                )
                                                showAddItemDropdown = false
                                                validationError = null
                                            }
                                        ) {
                                            Text("Add")
                                        }
                                        TextButton(onClick = { showAddItemDropdown = false }) {
                                            Text("Cancel")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (items.isEmpty()) {
                        Text("No items added to delivery. Add products above or select a schedule.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    } else {
                        for ((index, item) in items.withIndex()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.menuItemNameSnapshot, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                        Text("Planned: ${item.plannedQty} | Price: ${item.unitPricePaise.toRupees()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = item.deliveredQty.toString(),
                                            onValueChange = { newQty ->
                                                val q = newQty.toIntOrNull() ?: 0
                                                items[index] = item.copy(deliveredQty = q, totalPaise = q * item.unitPricePaise)
                                            },
                                            label = { Text("Actual Qty") },
                                            modifier = Modifier.width(110.dp),
                                            singleLine = true
                                        )

                                        IconButton(onClick = { items.removeAt(index) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (deliveryDate.isBlank()) {
                                validationError = "Delivery date is required."
                                return@Button
                            }
                            if (items.isEmpty()) {
                                validationError = "At least one product line item is required."
                                return@Button
                            }
                            if (items.none { it.deliveredQty > 0 }) {
                                validationError = "At least one item must have a positive delivered quantity."
                                return@Button
                            }
                            for (item in items) {
                                if (item.deliveredQty < 0) {
                                    validationError = "Delivered quantities cannot be negative."
                                    return@Button
                                }
                            }

                            val sched = schedules.find { it.scheduleId == selectedScheduleId }
                            val slot = sched?.slots?.find { it.slotId == selectedSlotId }

                            val delivery = (deliveryToEdit ?: CorporateDelivery()).copy(
                                customerId = customer.customerId,
                                customerNameSnapshot = customer.companyName,
                                scheduleId = selectedScheduleId,
                                slotId = selectedSlotId,
                                slotNameSnapshot = slot?.slotName ?: "Custom Delivery",
                                deliveryDate = deliveryDate.trim(),
                                deliveryTimeSlot = slot?.plannedTime ?: "08:00",
                                items = items.toList(),
                                status = "DRAFT"
                            )

                            onSave(delivery, isEdit)
                        }
                    ) {
                        Text(if (isEdit) "Update Draft" else "Save as Draft")
                    }
                }
            }
        }
    }
}
