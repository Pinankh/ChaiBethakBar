package com.pinankh.chaibethakbar.ui.inventory

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pinankh.chaibethakbar.model.InventoryItem
import com.pinankh.chaibethakbar.model.StockMovement
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockAdjustmentScreen(
    onNavigateBack: () -> Unit,
    viewModel: StockMovementViewModel = viewModel()
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("New Adjustment", "Movement History")

    val successMessage by viewModel.successMessage.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(successMessage, errorMessage) {
        successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
            selectedTab = 1
        }
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Stock Adjustments") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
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
                NewAdjustmentTab(viewModel)
            } else {
                MovementHistoryTab(viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewAdjustmentTab(viewModel: StockMovementViewModel) {
    val items by viewModel.inventoryItems.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var selectedItem by remember { mutableStateOf<InventoryItem?>(null) }
    var movementType by remember { mutableStateOf("STOCK_ADJUSTMENT_OUT") }
    var quantity by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var referenceNumber by remember { mutableStateOf("") }

    var expandedItemDropdown by remember { mutableStateOf(false) }
    var expandedTypeDropdown by remember { mutableStateOf(false) }

    val movementTypes = listOf(
        "STOCK_ADJUSTMENT_IN" to "Manual IN",
        "STOCK_ADJUSTMENT_OUT" to "Manual OUT",
        "DAMAGE_OUT" to "Damage",
        "EXPIRY_OUT" to "Expiry",
        "PURCHASE_RETURN_OUT" to "Purchase Return"
    )

    Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
        Text("Record Stock Adjustment", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(16.dp))

        ExposedDropdownMenuBox(
            expanded = expandedItemDropdown,
            onExpandedChange = { expandedItemDropdown = it }
        ) {
            OutlinedTextField(
                value = selectedItem?.name ?: "Select Item",
                onValueChange = {},
                readOnly = true,
                label = { Text("Inventory Item") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedItemDropdown) },
                modifier = Modifier.fillMaxWidth().menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expandedItemDropdown,
                onDismissRequest = { expandedItemDropdown = false }
            ) {
                items.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(item.name) },
                        onClick = {
                            selectedItem = item
                            expandedItemDropdown = false
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        ExposedDropdownMenuBox(
            expanded = expandedTypeDropdown,
            onExpandedChange = { expandedTypeDropdown = it }
        ) {
            OutlinedTextField(
                value = movementTypes.find { it.first == movementType }?.second ?: movementType,
                onValueChange = {},
                readOnly = true,
                label = { Text("Adjustment Type") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedTypeDropdown) },
                modifier = Modifier.fillMaxWidth().menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expandedTypeDropdown,
                onDismissRequest = { expandedTypeDropdown = false }
            ) {
                movementTypes.forEach { typePair ->
                    DropdownMenuItem(
                        text = { Text(typePair.second) },
                        onClick = {
                            movementType = typePair.first
                            expandedTypeDropdown = false
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = quantity,
            onValueChange = { quantity = it.filter { ch -> ch.isDigit() } },
            label = { Text("Quantity (${selectedItem?.baseUnit ?: "Units"})") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = reason,
            onValueChange = { reason = it },
            label = { Text("Reason (Required for most adjustments)") },
            modifier = Modifier.fillMaxWidth()
        )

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
                selectedItem?.let { item ->
                    viewModel.submitStockAdjustment(
                        item, movementType, quantity, reason, notes, referenceNumber
                    )
                }
            },
            enabled = !isLoading && selectedItem != null && quantity.isNotBlank(),
            modifier = Modifier.align(Alignment.End)
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
            } else {
                Text("Submit Adjustment")
            }
        }
    }
}

@Composable
fun MovementHistoryTab(viewModel: StockMovementViewModel) {
    val movements by viewModel.stockMovements.collectAsState()

    if (movements.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No stock movements found.")
        }
    } else {
        Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Stock movements are recorded here. Pending backend projection reconciliation to reflect in current stock balances.",
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            LazyColumn {
                items(movements, key = { it.movementId }) { movement ->
                    MovementItemRow(movement)
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
fun MovementItemRow(movement: StockMovement) {
    val df = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    val dateStr = movement.createdAt?.toDate()?.let { df.format(it) } ?: "Pending"

    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(movement.itemSnapshotName, style = MaterialTheme.typography.titleMedium)
            Text(dateStr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (movement.reason.isNotBlank()) {
                Text("Reason: ${movement.reason}", style = MaterialTheme.typography.bodySmall)
            }
            if (movement.referenceNumber.isNotBlank()) {
                Text("Ref: ${movement.referenceNumber}", style = MaterialTheme.typography.bodySmall)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                "${if (movement.movementType.endsWith("IN")) "+" else "-"}${movement.quantityBaseUnits} ${movement.baseUnit}",
                style = MaterialTheme.typography.titleMedium,
                color = if (movement.movementType.endsWith("IN")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
            Text(movement.movementType, style = MaterialTheme.typography.labelSmall)
        }
    }
}
