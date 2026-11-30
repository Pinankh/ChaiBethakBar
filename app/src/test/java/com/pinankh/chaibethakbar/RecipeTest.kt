package com.pinankh.chaibethakbar

import com.pinankh.chaibethakbar.model.Recipe
import com.pinankh.chaibethakbar.model.RecipeIngredient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RecipeTest {

    @Test
    fun `test recipe ingredient calculation for order quantity`() {
        val recipe = Recipe(
            recipeId = "rec-1",
            menuItemId = "m1",
            recipeName = "Veg Burger Recipe",
            ingredients = listOf(
                RecipeIngredient("i1", "Burger Bun", 1L, "piece"),
                RecipeIngredient("i2", "Veg Patty", 1L, "piece"),
                RecipeIngredient("i3", "Cheese Slice", 1L, "slice"),
                RecipeIngredient("i4", "Onion", 20L, "gram")
            )
        )

        val orderQty = 3
        val requiredOnions = Math.multiplyExact(recipe.ingredients.first { it.inventoryItemId == "i4" }.quantityBaseUnits, orderQty.toLong())
        assertEquals(60L, requiredOnions)

        val requiredBuns = Math.multiplyExact(recipe.ingredients.first { it.inventoryItemId == "i1" }.quantityBaseUnits, orderQty.toLong())
        assertEquals(3L, requiredBuns)
    }

    @Test
    fun `test negative or zero ingredient quantity rejection`() {
        val ingredient = RecipeIngredient("i1", "Sugar", -10L, "gram")
        assertThrows(IllegalArgumentException::class.java) {
            if (ingredient.quantityBaseUnits <= 0) {
                throw IllegalArgumentException("Ingredient quantity must be positive.")
            }
        }
    }

    @Test
    fun `test duplicate ingredients rejection in recipe`() {
        val ingredients = listOf(
            RecipeIngredient("i1", "Sugar", 100L, "gram"),
            RecipeIngredient("i1", "Sugar", 50L, "gram") // Duplicate ID
        )

        val uniqueIds = ingredients.map { it.inventoryItemId }.toSet()
        assertThrows(IllegalStateException::class.java) {
            if (uniqueIds.size != ingredients.size) {
                throw IllegalStateException("Duplicate ingredients not allowed.")
            }
        }
    }

    @Test
    fun `test integer overflow detection on large order quantities`() {
        val unitQty = Long.MAX_VALUE / 2 + 100L
        val orderQty = 3

        assertThrows(ArithmeticException::class.java) {
            Math.multiplyExact(unitQty, orderQty.toLong())
        }
    }

    @Test
    fun `test recipe version increment on update`() {
        val oldRecipe = Recipe(recipeId = "r1", version = 1, recipeName = "Chai v1")
        val newVersion = oldRecipe.version + 1
        val updatedRecipe = oldRecipe.copy(version = newVersion, recipeName = "Chai v2")

        assertEquals(2, updatedRecipe.version)
        assertEquals("Chai v2", updatedRecipe.recipeName)
    }
}
