package com.pinankh.chaibethakbar.ui.recipe

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pinankh.chaibethakbar.model.InventoryItem
import com.pinankh.chaibethakbar.model.MenuItem
import com.pinankh.chaibethakbar.model.Recipe
import com.pinankh.chaibethakbar.model.RecipeIngredient

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeManagerScreen(
    viewModel: RecipeViewModel,
    onBack: () -> Unit,
    onOpenConsumptionHistory: () -> Unit
) {
    val recipes by viewModel.recipes.collectAsStateWithLifecycle()
    val menuItems by viewModel.menuItems.collectAsStateWithLifecycle()
    val inventoryItems by viewModel.inventoryItems.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val successMessage by viewModel.successMessage.collectAsStateWithLifecycle()

    var editingRecipeItem by remember { mutableStateOf<Pair<MenuItem, Recipe?>?>(null) }
    var showHistoryDialog by remember { mutableStateOf(false) }

    val filteredMenuItems = menuItems.filter { item ->
        searchQuery.isBlank() || item.name.contains(searchQuery, ignoreCase = true) || item.category.contains(searchQuery, ignoreCase = true)
    }

    val recipeMap = recipes.associateBy { it.menuItemId }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recipe Manager", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Button(
                        onClick = onOpenConsumptionHistory,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Consumption History")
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
            // Search Bar & Banner
            Surface(
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        label = { Text("Search menu items for recipes...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(errorMessage!!, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                    }
                    if (!successMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(successMessage!!, color = Color(0xFF2E7D32), fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // Menu items list with recipe status
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredMenuItems, key = { it.id }) { menuItem ->
                    val recipe = recipeMap[menuItem.id]
                    MenuItemRecipeCard(
                        menuItem = menuItem,
                        recipe = recipe,
                        onClick = {
                            editingRecipeItem = Pair(menuItem, recipe)
                        },
                        onToggleActive = {
                            if (recipe != null) {
                                viewModel.toggleRecipeActive(recipe)
                            }
                        }
                    )
                }
            }
        }
    }

    // Recipe Editor Dialog
    if (editingRecipeItem != null) {
        val (menuItem, existingRecipe) = editingRecipeItem!!
        RecipeEditorDialog(
            menuItem = menuItem,
            existingRecipe = existingRecipe,
            inventoryItems = inventoryItems,
            onDismiss = { editingRecipeItem = null },
            onSave = { recipeToSave ->
                viewModel.saveRecipe(recipeToSave)
                editingRecipeItem = null
            },
            onDelete = if (existingRecipe != null) {
                {
                    viewModel.deleteRecipe(existingRecipe.recipeId)
                    editingRecipeItem = null
                }
            } else null
        )
    }
}

@Composable
fun MenuItemRecipeCard(
    menuItem: MenuItem,
    recipe: Recipe?,
    onClick: () -> Unit,
    onToggleActive: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(menuItem.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = if (menuItem.isVeg) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = if (menuItem.isVeg) "VEG" else "NON-VEG",
                            color = if (menuItem.isVeg) Color(0xFF2E7D32) else Color(0xFFC62828),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("Category: ${menuItem.category} • Price: ₹${menuItem.pricePaise / 100.0}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))

                if (recipe != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Badge(containerColor = if (recipe.isActive) Color(0xFFE8F5E9) else Color(0xFFFFCCBC)) {
                            Text(
                                text = if (recipe.isActive) "Active Recipe (v${recipe.version})" else "Inactive Recipe (v${recipe.version})",
                                color = if (recipe.isActive) Color(0xFF2E7D32) else Color(0xFFD84315),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(4.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("${recipe.ingredients.size} ingredients", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    Badge(containerColor = Color(0xFFFFF3E0)) {
                        Text("No Recipe Assigned", color = Color(0xFFEF6C00), fontWeight = FontWeight.Bold, modifier = Modifier.padding(4.dp))
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                if (recipe != null) {
                    Switch(
                        checked = recipe.isActive,
                        onCheckedChange = { onToggleActive() }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = onClick) {
                    Text(if (recipe != null) "Edit Recipe" else "Create Recipe")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeEditorDialog(
    menuItem: MenuItem,
    existingRecipe: Recipe?,
    inventoryItems: List<InventoryItem>,
    onDismiss: () -> Unit,
    onSave: (Recipe) -> Unit,
    onDelete: (() -> Unit)?
) {
    var recipeName by remember { mutableStateOf(existingRecipe?.recipeName ?: "${menuItem.name} Standard Recipe") }
    var description by remember { mutableStateOf(existingRecipe?.description ?: "") }
    var isActive by remember { mutableStateOf(existingRecipe?.isActive ?: true) }
    var ingredients by remember {
        mutableStateOf(existingRecipe?.ingredients ?: emptyList())
    }

    var showAddIngredientDialog by remember { mutableStateOf(false) }

    // Filter valid inventory items for recipe ingredients (INGREDIENT or PACKAGING only)
    val allowedInventoryItems = inventoryItems.filter { it.isActive && (it.itemType == "INGREDIENT" || it.itemType == "PACKAGING") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingRecipe != null) "Edit Recipe for ${menuItem.name}" else "Create Recipe for ${menuItem.name}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = recipeName,
                    onValueChange = { recipeName = it },
                    label = { Text("Recipe Name*") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description / Notes") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isActive, onCheckedChange = { isActive = it })
                    Text("Active Recipe")
                }

                Divider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ingredients (${ingredients.size})", fontWeight = FontWeight.Bold)
                    Button(onClick = { showAddIngredientDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Ingredient")
                    }
                }

                if (ingredients.isEmpty()) {
                    Text("No ingredients added yet. Click 'Add Ingredient' to select inventory items.", color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(ingredients, key = { it.inventoryItemId }) { ing ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ing.inventoryItemNameSnapshot, fontWeight = FontWeight.Bold)
                                        Text("Quantity: ${ing.quantityBaseUnits} ${ing.baseUnitSnapshot}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(
                                        onClick = {
                                            ingredients = ingredients.filter { it.inventoryItemId != ing.inventoryItemId }
                                        }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val recipe = Recipe(
                        recipeId = existingRecipe?.recipeId ?: "",
                        menuItemId = menuItem.id,
                        menuItemNameSnapshot = menuItem.name,
                        recipeName = recipeName.trim(),
                        description = description.trim(),
                        ingredients = ingredients,
                        isActive = isActive,
                        version = existingRecipe?.version ?: 1
                    )
                    onSave(recipe)
                },
                enabled = recipeName.isNotBlank() && ingredients.isNotEmpty()
            ) {
                Text("Save Recipe")
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                        Text("Delete")
                    }
                    Spacer(Modifier.width(8.dp))
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )

    if (showAddIngredientDialog) {
        AddIngredientDialog(
            allowedInventoryItems = allowedInventoryItems.filter { inv -> ingredients.none { it.inventoryItemId == inv.inventoryItemId } },
            onDismiss = { showAddIngredientDialog = false },
            onAdd = { newIng ->
                ingredients = ingredients + newIng
                showAddIngredientDialog = false
            }
        )
    }
}

@Composable
fun AddIngredientDialog(
    allowedInventoryItems: List<InventoryItem>,
    onDismiss: () -> Unit,
    onAdd: (RecipeIngredient) -> Unit
) {
    var selectedItem by remember { mutableStateOf<InventoryItem?>(allowedInventoryItems.firstOrNull()) }
    var quantityStr by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Recipe Ingredient") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (allowedInventoryItems.isEmpty()) {
                    Text("No available inventory items (Ingredients or Packaging) found, or all items are already added.", color = MaterialTheme.colorScheme.error)
                } else {
                    // Dropdown for inventory item selection
                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(selectedItem?.name ?: "Select Inventory Item")
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    }

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        allowedInventoryItems.forEach { item ->
                            DropdownMenuItem(
                                text = { Text("${item.name} (${item.baseUnit})") },
                                onClick = {
                                    selectedItem = item
                                    expanded = false
                                }
                            )
                        }
                    }

                    selectedItem?.let { item ->
                        Text("Base Unit: ${item.baseUnit} (Enter quantity in base units)", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    OutlinedTextField(
                        value = quantityStr,
                        onValueChange = { quantityStr = it },
                        label = { Text("Quantity in Base Units*") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = quantityStr.toLongOrNull() ?: 0L
                    val item = selectedItem
                    if (item != null && qty > 0L) {
                        onAdd(
                            RecipeIngredient(
                                inventoryItemId = item.inventoryItemId,
                                inventoryItemNameSnapshot = item.name,
                                quantityBaseUnits = qty,
                                baseUnitSnapshot = item.baseUnit
                            )
                        )
                    }
                },
                enabled = selectedItem != null && (quantityStr.toLongOrNull() ?: 0L) > 0L
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
