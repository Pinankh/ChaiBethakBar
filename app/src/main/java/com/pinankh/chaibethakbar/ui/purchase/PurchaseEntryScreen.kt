package com.pinankh.chaibethakbar.ui.purchase

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pinankh.chaibethakbar.model.InventoryItem
import com.pinankh.chaibethakbar.model.Purchase
import com.pinankh.chaibethakbar.model.PurchaseLine
import com.pinankh.chaibethakbar.model.Supplier
import com.pinankh.chaibethakbar.model.SupplierSnapshot
import com.pinankh.chaibethakbar.ui.theme.ChaiBethakBarTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseEntryScreen(
    purchase: Purchase,
    uiState: PurchaseUiState,
    viewModel: PurchaseViewModel
) {
    PurchaseEntryScreenContent(
        purchase = purchase,
        uiState = uiState,
        onClearCurrentPurchase = { viewModel.clearCurrentPurchase() },
        onSaveDraft = { viewModel.saveDraft() },
        onPostPurchase = { viewModel.postPurchase() },
        onUpdateSupplier = { viewModel.updateCurrentPurchaseSupplier(it) },
        onUpdateDetails = { inv, date, notes -> viewModel.updateCurrentPurchaseDetails(inv, date, notes) },
        onAddLine = { item, qty, rate, disc, taxType, taxPct -> viewModel.addPurchaseLine(item, qty, rate, disc, taxType, taxPct) },
        onRemoveLine = { viewModel.removePurchaseLine(it) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseEntryScreenContent(
    purchase: Purchase,
    uiState: PurchaseUiState,
    onClearCurrentPurchase: () -> Unit,
    onSaveDraft: () -> Unit,
    onPostPurchase: () -> Unit,
    onUpdateSupplier: (Supplier) -> Unit,
    onUpdateDetails: (String, String, String) -> Unit,
    onAddLine: (InventoryItem, Int, Long, Long, String, Int) -> Unit,
    onRemoveLine: (Int) -> Unit
) {
    val isDraft = purchase.status == "DRAFT"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isDraft) "Draft Purchase" else "Purchase Details") },
                navigationIcon = {
                    IconButton(onClick = onClearCurrentPurchase) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isDraft) {
                        TextButton(onClick = onSaveDraft) {
                            Text("Save Draft")
                        }
                        Button(onClick = onPostPurchase) {
                            Text("Post Purchase")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            uiState.error?.let { error ->
                Text(error, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(8.dp))
            }

            LazyColumn(modifier = Modifier.weight(1f)) {
                item {
                    SupplierSelectionSection(
                        purchase = purchase,
                        activeSuppliers = uiState.activeSuppliers.ifEmpty { uiState.suppliers },
                        isEditable = isDraft,
                        onSupplierSelected = onUpdateSupplier
                    )
                    Spacer(Modifier.height(16.dp))

                    InvoiceDetailsSection(
                        purchase = purchase,
                        isEditable = isDraft,
                        onDetailsChanged = onUpdateDetails
                    )
                    Spacer(Modifier.height(16.dp))

                    if (isDraft) {
                        AddItemSection(
                            activeItems = uiState.activeInventoryItems,
                            onAddItem = onAddLine
                        )
                        Spacer(Modifier.height(16.dp))
                    }
                }

                itemsIndexed(purchase.items) { index, line ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(modifier = Modifier.padding(8.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${line.inventoryItemName} (${line.purchaseUnit})")
                                Text("Qty: ${line.quantity} @ ₹${"%.2f".format(line.ratePaise / 100.0)}")
                                Text("Line Total: ₹${"%.2f".format(line.totalPaise / 100.0)}")
                            }
                            if (isDraft) {
                                IconButton(onClick = { onRemoveLine(index) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove")
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                Text("Subtotal: ₹${"%.2f".format(purchase.subtotalPaise / 100.0)}")
                Text("Discount: ₹${"%.2f".format(purchase.discountPaise / 100.0)}")
                Text("Tax: ₹${"%.2f".format(purchase.taxPaise / 100.0)}")
                Text("Total: ₹${"%.2f".format(purchase.totalPaise / 100.0)}", style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupplierSelectionSection(
    purchase: Purchase,
    activeSuppliers: List<Supplier>,
    isEditable: Boolean,
    onSupplierSelected: (Supplier) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Supplier Information", style = MaterialTheme.typography.titleMedium)
            if (isEditable) {
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        value = purchase.supplierSnapshot.name.ifBlank { "Select Supplier" },
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, true).fillMaxWidth(),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        activeSuppliers.forEach { supplier ->
                            DropdownMenuItem(
                                text = { Text(supplier.name) },
                                onClick = {
                                    onSupplierSelected(supplier)
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            } else {
                Text(purchase.supplierSnapshot.name)
                Text(purchase.supplierSnapshot.address)
                Text("GSTIN: ${purchase.supplierSnapshot.gstin}")
            }
        }
    }
}

@Composable
fun InvoiceDetailsSection(
    purchase: Purchase,
    isEditable: Boolean,
    onDetailsChanged: (String, String, String) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Invoice Details", style = MaterialTheme.typography.titleMedium)
            if (isEditable) {
                OutlinedTextField(
                    value = purchase.invoiceNumber,
                    onValueChange = { onDetailsChanged(it, purchase.purchaseDate, purchase.notes) },
                    label = { Text("Invoice Number") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = purchase.purchaseDate,
                    onValueChange = { onDetailsChanged(purchase.invoiceNumber, it, purchase.notes) },
                    label = { Text("Date (YYYY-MM-DD)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = purchase.notes,
                    onValueChange = { onDetailsChanged(purchase.invoiceNumber, purchase.purchaseDate, it) },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text("Invoice: ${purchase.invoiceNumber}")
                Text("Date: ${purchase.purchaseDate}")
                Text("Notes: ${purchase.notes}")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddItemSection(
    activeItems: List<InventoryItem>,
    onAddItem: (item: InventoryItem, qty: Int, rate: Long, disc: Long, taxType: String, taxPct: Int) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Add Item", style = MaterialTheme.typography.titleMedium)

            var expanded by remember { mutableStateOf(false) }
            var selectedItem by remember { mutableStateOf<InventoryItem?>(null) }
            var qtyStr by remember { mutableStateOf("") }
            var rateStr by remember { mutableStateOf("") }
            var discStr by remember { mutableStateOf("") }

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it }
            ) {
                OutlinedTextField(
                    value = selectedItem?.name ?: "Select Item",
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, true).fillMaxWidth(),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    activeItems.forEach { item ->
                        DropdownMenuItem(
                            text = { Text("${item.name} (${item.purchaseUnit})") },
                            onClick = {
                                selectedItem = item
                                rateStr = (item.defaultPurchaseRatePaise / 100.0).toString()
                                expanded = false
                            }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = qtyStr,
                    onValueChange = { qtyStr = it },
                    label = { Text("Qty") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = rateStr,
                    onValueChange = { rateStr = it },
                    label = { Text("Rate (₹)") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = discStr,
                    onValueChange = { discStr = it },
                    label = { Text("Disc (₹)") },
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = {
                    val item = selectedItem ?: return@Button
                    val qty = qtyStr.toIntOrNull() ?: return@Button
                    val rate = (rateStr.toDoubleOrNull()?.times(100))?.toLong() ?: return@Button
                    val disc = (discStr.toDoubleOrNull()?.times(100))?.toLong() ?: 0L

                    // For Phase 10 we assume tax is handled simply, e.g. "NONE", 0.
                    // Or could be added via UI. Hardcoded to NONE for simplicity unless specified.
                    onAddItem(item, qty, rate, disc, "NONE", 0)

                    selectedItem = null
                    qtyStr = ""
                    rateStr = ""
                    discStr = ""
                },
                modifier = Modifier.align(Alignment.End).padding(top = 8.dp)
            ) {
                Text("Add")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PurchaseEntryScreenPreview() {
    ChaiBethakBarTheme {
        PurchaseEntryScreenContent(
            purchase = Purchase(
                purchaseId = "p1",
                supplierId = "s1",
                supplierSnapshot = SupplierSnapshot(
                    supplierId = "s1",
                    name = "ABC Dairy Farm",
                    contactPerson = "Ramesh",
                    phone = "9876543210",
                    gstin = "24AAAAA0000A1Z5",
                    address = "12 Market Road, Ahmedabad"
                ),
                invoiceNumber = "INV-2023-001",
                purchaseDate = "2023-10-25",
                status = "DRAFT",
                items = listOf(
                    PurchaseLine(
                        inventoryItemName = "Milk",
                        purchaseUnit = "Litre",
                        quantity = 10,
                        ratePaise = 5000L,
                        totalPaise = 50000L
                    )
                ),
                subtotalPaise = 50000L,
                totalPaise = 50000L
            ),
            uiState = PurchaseUiState(
                activeSuppliers = listOf(
                    Supplier(supplierId = "s1", name = "ABC Dairy Farm")
                ),
                activeInventoryItems = listOf(
                    InventoryItem(inventoryItemId = "i1", name = "Milk", purchaseUnit = "Litre", defaultPurchaseRatePaise = 5000L)
                )
            ),
            onClearCurrentPurchase = {},
            onSaveDraft = {},
            onPostPurchase = {},
            onUpdateSupplier = {},
            onUpdateDetails = { _, _, _ -> },
            onAddLine = { _, _, _, _, _, _ -> },
            onRemoveLine = {}
        )
    }
}
