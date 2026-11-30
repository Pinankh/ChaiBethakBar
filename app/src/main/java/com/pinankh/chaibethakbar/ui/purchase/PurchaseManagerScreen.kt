package com.pinankh.chaibethakbar.ui.purchase

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pinankh.chaibethakbar.model.InventoryItem
import com.pinankh.chaibethakbar.model.Purchase
import com.pinankh.chaibethakbar.model.Supplier
import com.pinankh.chaibethakbar.model.SupplierSnapshot
import com.pinankh.chaibethakbar.ui.theme.ChaiBethakBarTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseManagerScreen(
    viewModel: PurchaseViewModel = viewModel(),
    onBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    PurchaseManagerScreenContent(
        uiState = uiState,
        onBack = onBack,
        onStartNewPurchase = { viewModel.startNewPurchase() },
        onSelectPurchase = { viewModel.selectPurchase(it) },
        onCancelPurchase = { viewModel.cancelPurchase(it) },
        onClearError = { viewModel.clearError() },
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
fun PurchaseManagerScreenContent(
    uiState: PurchaseUiState,
    onBack: () -> Unit,
    onStartNewPurchase: () -> Unit,
    onSelectPurchase: (Purchase) -> Unit,
    onCancelPurchase: (String) -> Unit,
    onClearError: () -> Unit,
    onClearCurrentPurchase: () -> Unit,
    onSaveDraft: () -> Unit,
    onPostPurchase: () -> Unit,
    onUpdateSupplier: (Supplier) -> Unit,
    onUpdateDetails: (String, String, String) -> Unit,
    onAddLine: (InventoryItem, Int, Long, Long, String, Int) -> Unit,
    onRemoveLine: (Int) -> Unit
) {
    if (uiState.currentPurchase != null) {
        PurchaseEntryScreenContent(
            purchase = uiState.currentPurchase,
            uiState = uiState,
            onClearCurrentPurchase = onClearCurrentPurchase,
            onSaveDraft = onSaveDraft,
            onPostPurchase = onPostPurchase,
            onUpdateSupplier = onUpdateSupplier,
            onUpdateDetails = onUpdateDetails,
            onAddLine = onAddLine,
            onRemoveLine = onRemoveLine
        )
    } else {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Purchases") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        Button(onClick = onStartNewPurchase) {
                            Icon(Icons.Default.Add, contentDescription = "New Purchase")
                            Spacer(Modifier.width(4.dp))
                            Text("New Purchase")
                        }
                    }
                )
            }
        ) { padding ->
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                } else if (uiState.purchases.isEmpty()) {
                    Text("No purchases found.", modifier = Modifier.align(Alignment.Center))
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(uiState.purchases) { purchase ->
                            PurchaseHistoryCard(
                                purchase = purchase,
                                onSelect = { onSelectPurchase(purchase) },
                                onCancel = { onCancelPurchase(purchase.purchaseId) }
                            )
                        }
                    }
                }

                uiState.error?.let { error ->
                    Snackbar(
                        modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                        action = {
                            TextButton(onClick = onClearError) {
                                Text("Dismiss")
                            }
                        }
                    ) {
                        Text(error)
                    }
                }
            }
        }
    }
}

@Composable
fun PurchaseHistoryCard(
    purchase: Purchase,
    onSelect: () -> Unit,
    onCancel: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onSelect
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Invoice: ${purchase.invoiceNumber.ifBlank { "N/A" }}",
                    style = MaterialTheme.typography.titleMedium
                )
                Badge(
                    containerColor = when(purchase.status) {
                        "POSTED" -> MaterialTheme.colorScheme.primaryContainer
                        "CANCELLED" -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(purchase.status)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text("Supplier: ${purchase.supplierSnapshot.name}")
            Text("Date: ${purchase.purchaseDate.ifBlank { "N/A" }}")
            Text("Total: ₹${"%.2f".format(purchase.totalPaise / 100.0)}")

            if (purchase.status == "POSTED") {
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = onCancel, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                    Text("Cancel Purchase")
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PurchaseManagerScreenPreview() {
    ChaiBethakBarTheme {
        PurchaseManagerScreenContent(
            uiState = PurchaseUiState(
                isLoading = false,
                purchases = listOf(
                    Purchase(
                        purchaseId = "p1",
                        invoiceNumber = "INV-001",
                        purchaseDate = "2025-02-26",
                        status = "POSTED",
                        supplierSnapshot = SupplierSnapshot(
                            name = "Supreme Chai Suppliers",
                            address = "Ahmedabad"
                        ),
                        totalPaise = 150000L
                    ),
                    Purchase(
                        purchaseId = "p2",
                        invoiceNumber = "INV-002",
                        purchaseDate = "2025-02-25",
                        status = "DRAFT",
                        supplierSnapshot = SupplierSnapshot(
                            name = "Fresh Dairy Farm",
                            address = "Gandhinagar"
                        ),
                        totalPaise = 85000L
                    )
                )
            ),
            onBack = {},
            onStartNewPurchase = {},
            onSelectPurchase = {},
            onCancelPurchase = {},
            onClearError = {},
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

