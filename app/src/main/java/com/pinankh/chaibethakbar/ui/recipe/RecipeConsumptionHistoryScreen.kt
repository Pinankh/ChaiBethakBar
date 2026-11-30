package com.pinankh.chaibethakbar.ui.recipe

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pinankh.chaibethakbar.model.StockMovement
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeConsumptionHistoryScreen(
    viewModel: RecipeViewModel,
    onBack: () -> Unit
) {
    val stockMovements by viewModel.stockMovements.collectAsStateWithLifecycle()

    // Filter stock movements that are SALE_OUT
    val saleOutMovements = stockMovements.filter { it.movementType == "SALE_OUT" }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recipe Consumption History", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (saleOutMovements.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No recipe consumption records found from settled sales yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(saleOutMovements, key = { it.movementId }) { movement ->
                        ConsumptionMovementCard(movement)
                    }
                }
            }
        }
    }
}

@Composable
fun ConsumptionMovementCard(movement: StockMovement) {
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US) }
    val dateStr = movement.operationTimestamp?.toDate()?.let { dateFormat.format(it) } ?: "Recent"

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(movement.itemSnapshotName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Badge(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        text = "-${movement.quantityBaseUnits} ${movement.baseUnit}",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Text("Order ID: ${movement.orderId.take(8)}...", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (movement.recipeId.isNotBlank()) {
                Text("Recipe Version: v${movement.recipeVersion}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("Date: $dateStr", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
        }
    }
}
