package com.pinankh.chaibethakbar.ui.supplier

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pinankh.chaibethakbar.model.Purchase
import com.pinankh.chaibethakbar.model.Supplier
import com.pinankh.chaibethakbar.model.SupplierPayment
import com.pinankh.chaibethakbar.ui.theme.ChaiBethakBarTheme
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupplierPaymentScreen(
    onNavigateBack: () -> Unit,
    viewModel: SupplierPaymentViewModel = viewModel()
) {
    val suppliers by viewModel.suppliers.collectAsState()
    val selectedSupplier by viewModel.selectedSupplier.collectAsState()
    val purchases by viewModel.supplierPurchases.collectAsState()
    val payments by viewModel.supplierPayments.collectAsState()

    val successMessage by viewModel.successMessage.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    SupplierPaymentScreenContent(
        onNavigateBack = onNavigateBack,
        suppliers = suppliers,
        selectedSupplier = selectedSupplier,
        purchases = purchases,
        payments = payments,
        successMessage = successMessage,
        errorMessage = errorMessage,
        isLoading = isLoading,
        onSelectSupplier = { viewModel.selectSupplier(it) },
        onClearMessages = { viewModel.clearMessages() },
        onSubmitPayment = { supplier, purchase, amount, paymentMode, referenceNumber, notes ->
            viewModel.submitPayment(supplier, purchase, amount, paymentMode, referenceNumber, notes)
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupplierPaymentScreenContent(
    onNavigateBack: () -> Unit,
    suppliers: List<Supplier>,
    selectedSupplier: Supplier?,
    purchases: List<Purchase>,
    payments: List<SupplierPayment>,
    successMessage: String?,
    errorMessage: String?,
    isLoading: Boolean,
    onSelectSupplier: (Supplier?) -> Unit,
    onClearMessages: () -> Unit,
    onSubmitPayment: (Supplier, Purchase?, String, String, String, String) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("New Payment", "Ledger & History")
    val snackbarHostState = remember { SnackbarHostState() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(successMessage, errorMessage) {
        successMessage?.let {
            snackbarHostState.showSnackbar(it)
            onClearMessages()
            selectedTab = 1
        }
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            onClearMessages()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Supplier Payments") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            focusManager.clearFocus(true)
                            keyboardController?.hide()
                        }
                    )
                }
        ) {
            // Supplier Selection
            var expandedSupplierDropdown by remember { mutableStateOf(false) }
            Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                ExposedDropdownMenuBox(
                    expanded = expandedSupplierDropdown,
                    onExpandedChange = { expandedSupplierDropdown = it }
                ) {
                    OutlinedTextField(
                        value = selectedSupplier?.name ?: "Select Supplier",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Supplier") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedSupplierDropdown) },
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = expandedSupplierDropdown,
                        onDismissRequest = { expandedSupplierDropdown = false }
                    ) {
                        suppliers.forEach { supplier ->
                            DropdownMenuItem(
                                text = { Text(supplier.name) },
                                onClick = {
                                    onSelectSupplier(supplier)
                                    expandedSupplierDropdown = false
                                }
                            )
                        }
                    }
                }
            }

            if (selectedSupplier != null) {
                TabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title) }
                        )
                    }
                }

                if (selectedTab == 0) {
                    NewPaymentTab(isLoading, selectedSupplier, purchases, onSubmitPayment)
                } else {
                    SupplierLedgerTab(purchases, payments)
                }
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Please select a supplier first.")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewPaymentTab(
    isLoading: Boolean,
    supplier: Supplier,
    purchases: List<Purchase>,
    onSubmitPayment: (Supplier, Purchase?, String, String, String, String) -> Unit
) {
    var selectedPurchase by remember { mutableStateOf<Purchase?>(null) }
    var amount by remember { mutableStateOf("") }
    var paymentMode by remember { mutableStateOf("CASH") }
    var referenceNumber by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var expandedPurchaseDropdown by remember { mutableStateOf(false) }
    var expandedModeDropdown by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val pendingPurchases = purchases.filter { it.status == "POSTED" && it.outstandingAmountPaise > 0 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        focusManager.clearFocus(true)
                        keyboardController?.hide()
                    }
                )
            }
            .padding(16.dp)
    ) {
        Text("Record Payment", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(16.dp))

        ExposedDropdownMenuBox(
            expanded = expandedPurchaseDropdown,
            onExpandedChange = { expandedPurchaseDropdown = it }
        ) {
            OutlinedTextField(
                value = selectedPurchase?.let { "Inv: ${it.invoiceNumber} (Due: ₹${it.outstandingAmountPaise / 100.0})" } ?: "Advance / No Invoice",
                onValueChange = {},
                readOnly = true,
                label = { Text("Against Purchase") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedPurchaseDropdown) },
                modifier = Modifier.fillMaxWidth().menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expandedPurchaseDropdown,
                onDismissRequest = { expandedPurchaseDropdown = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Advance / No Invoice") },
                    onClick = {
                        selectedPurchase = null
                        expandedPurchaseDropdown = false
                    }
                )
                pendingPurchases.forEach { purchase ->
                    DropdownMenuItem(
                        text = { Text("Inv: ${purchase.invoiceNumber} (Due: ₹${purchase.outstandingAmountPaise / 100.0})") },
                        onClick = {
                            selectedPurchase = purchase
                            amount = (purchase.outstandingAmountPaise / 100.0).toString()
                            expandedPurchaseDropdown = false
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = amount,
            onValueChange = { amount = it },
            label = { Text("Amount (₹)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        ExposedDropdownMenuBox(
            expanded = expandedModeDropdown,
            onExpandedChange = { expandedModeDropdown = it }
        ) {
            OutlinedTextField(
                value = paymentMode,
                onValueChange = {},
                readOnly = true,
                label = { Text("Payment Mode") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedModeDropdown) },
                modifier = Modifier.fillMaxWidth().menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expandedModeDropdown,
                onDismissRequest = { expandedModeDropdown = false }
            ) {
                listOf("CASH", "ONLINE").forEach { mode ->
                    DropdownMenuItem(
                        text = { Text(mode) },
                        onClick = {
                            paymentMode = mode
                            expandedModeDropdown = false
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = referenceNumber,
            onValueChange = { referenceNumber = it },
            label = { Text("Reference Number (Optional)") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Notes (Optional)") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3
        )

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {
                onSubmitPayment(
                    supplier, selectedPurchase, amount, paymentMode, referenceNumber, notes
                )
            },
            enabled = !isLoading && amount.isNotBlank(),
            modifier = Modifier.align(Alignment.End)
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
            } else {
                Text("Submit Payment")
            }
        }
    }
}

@Composable
fun SupplierLedgerTab(purchases: List<Purchase>, payments: List<SupplierPayment>) {
    val postedPurchases = purchases.filter { it.status == "POSTED" }
    val totalPurchasesPaise = postedPurchases.sumOf { it.totalPaise }
    val totalPaymentsPaise = payments.sumOf { it.amountPaise }
    val outstandingPaise = totalPurchasesPaise - totalPaymentsPaise

    val df = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Ledger Summary", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Purchases:")
                    Text("₹${totalPurchasesPaise / 100.0}")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Payments:")
                    Text("₹${totalPaymentsPaise / 100.0}")
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (outstandingPaise >= 0) "Outstanding Balance:" else "Advance Balance:", style = MaterialTheme.typography.titleSmall)
                    Text("₹${Math.abs(outstandingPaise) / 100.0}", style = MaterialTheme.typography.titleSmall)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Recent Payments", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))

        if (payments.isEmpty()) {
            Text("No payments found.")
        } else {
            LazyColumn {
                items(payments, key = { it.paymentId }) { payment ->
                    val dateStr = payment.createdAt?.toDate()?.let { df.format(it) } ?: payment.paymentDate
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dateStr, style = MaterialTheme.typography.bodyMedium)
                            if (payment.purchaseId.isNotBlank()) {
                                Text("Against Purchase ID: ${payment.purchaseId.take(8)}...", style = MaterialTheme.typography.bodySmall)
                            } else {
                                Text("Advance / No Invoice", style = MaterialTheme.typography.bodySmall)
                            }
                            if (payment.referenceNumber.isNotBlank()) {
                                Text("Ref: ${payment.referenceNumber}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("₹${payment.amountPaise / 100.0}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text(payment.paymentMode, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SupplierPaymentScreenPreview() {
    ChaiBethakBarTheme {
        SupplierPaymentScreenContent(
            onNavigateBack = {},
            suppliers = listOf(
                Supplier(
                    supplierId = "1",
                    name = "Supreme Chai Suppliers",
                    contactPerson = "Rahul Sharma",
                    phone = "9876543210",
                    city = "Ahmedabad",
                    gstin = "24AAAAA0000A1Z5",
                    isActive = true
                )
            ),
            selectedSupplier = Supplier(
                supplierId = "1",
                name = "Supreme Chai Suppliers",
                contactPerson = "Rahul Sharma",
                phone = "9876543210",
                city = "Ahmedabad",
                gstin = "24AAAAA0000A1Z5",
                isActive = true
            ),
            purchases = listOf(
                Purchase(
                    purchaseId = "p1",
                    invoiceNumber = "INV-001",
                    purchaseDate = "2025-02-26",
                    status = "POSTED",
                    totalPaise = 150000L,
                    outstandingAmountPaise = 50000L
                )
            ),
            payments = listOf(
                SupplierPayment(
                    paymentId = "pay1",
                    supplierId = "1",
                    supplierNameSnapshot = "Supreme Chai Suppliers",
                    amountPaise = 100000L,
                    paymentMode = "CASH",
                    paymentDate = "2025-02-25"
                )
            ),
            successMessage = null,
            errorMessage = null,
            isLoading = false,
            onSelectSupplier = {},
            onClearMessages = {},
            onSubmitPayment = { _, _, _, _, _, _ -> }
        )
    }
}
