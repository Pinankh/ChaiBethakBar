package com.pinankh.chaibethakbar.ui.recipe

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pinankh.chaibethakbar.data.PosRepository
import com.pinankh.chaibethakbar.model.InventoryItem
import com.pinankh.chaibethakbar.model.MenuItem
import com.pinankh.chaibethakbar.model.Recipe
import com.pinankh.chaibethakbar.model.StockMovement
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class RecipeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PosRepository.getInstance()

    val recipes: StateFlow<List<Recipe>> = repository.observeRecipes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val menuItems: StateFlow<List<MenuItem>> = repository.getMenuFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inventoryItems: StateFlow<List<InventoryItem>> = repository.observeInventoryItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stockMovements: StateFlow<List<StockMovement>> = repository.observeStockMovements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    fun saveRecipe(recipe: Recipe) {
        viewModelScope.launch {
            _isLoading.value = true
            clearMessages()
            try {
                if (recipe.recipeName.isBlank()) {
                    _errorMessage.value = "Recipe name cannot be blank."
                    return@launch
                }
                if (recipe.menuItemId.isBlank()) {
                    _errorMessage.value = "Please select a menu item for this recipe."
                    return@launch
                }
                if (recipe.ingredients.isEmpty()) {
                    _errorMessage.value = "A recipe must contain at least one ingredient."
                    return@launch
                }

                val uniqueIds = recipe.ingredients.map { it.inventoryItemId }.toSet()
                if (uniqueIds.size != recipe.ingredients.size) {
                    _errorMessage.value = "Duplicate ingredients are not allowed in the same recipe."
                    return@launch
                }

                for (ing in recipe.ingredients) {
                    if (ing.quantityBaseUnits <= 0L) {
                        _errorMessage.value = "Ingredient quantity for '${ing.inventoryItemNameSnapshot}' must be greater than zero."
                        return@launch
                    }
                }

                repository.saveRecipe(recipe)
                _successMessage.value = "Recipe '${recipe.recipeName}' saved successfully."
            } catch (e: Exception) {
                _errorMessage.value = "Error: ${e.localizedMessage ?: e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteRecipe(recipeId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            clearMessages()
            try {
                repository.deleteRecipe(recipeId)
                _successMessage.value = "Recipe deleted successfully."
            } catch (e: Exception) {
                _errorMessage.value = "Error: ${e.localizedMessage ?: e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun toggleRecipeActive(recipe: Recipe) {
        viewModelScope.launch {
            try {
                val updated = recipe.copy(isActive = !recipe.isActive)
                repository.saveRecipe(updated)
                _successMessage.value = "Recipe '${updated.recipeName}' status updated."
            } catch (e: Exception) {
                _errorMessage.value = "Error: ${e.localizedMessage ?: e.message}"
            }
        }
    }
}
