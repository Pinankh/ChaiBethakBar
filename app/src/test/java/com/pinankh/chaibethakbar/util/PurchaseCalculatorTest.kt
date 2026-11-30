package com.pinankh.chaibethakbar.util

import com.pinankh.chaibethakbar.model.PurchaseLine
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.Assert.assertThrows

class PurchaseCalculatorTest {

    @Test
    fun calculateBaseQuantity_validInput_returnsCorrectly() {
        assertEquals(5000L, PurchaseCalculator.calculateBaseQuantity(5, 1000L))
        assertEquals(0L, PurchaseCalculator.calculateBaseQuantity(0, 1000L))
    }

    @Test
    fun calculateBaseQuantity_invalidInput_throwsException() {
        assertThrows(IllegalArgumentException::class.java) {
            PurchaseCalculator.calculateBaseQuantity(-1, 1000L)
        }
        assertThrows(IllegalArgumentException::class.java) {
            PurchaseCalculator.calculateBaseQuantity(5, 0L)
        }
    }

    @Test
    fun calculateLineTotal_validInput_returnsCorrectly() {
        val result = PurchaseCalculator.calculateLineTotal(
            quantity = 2,
            ratePaise = 10000L, // 100
            discountPaise = 2000L, // 20
            taxType = "GST",
            taxPercent = 5
        )

        // Gross = 200, After Discount = 180
        // 5% of 180 = 9 (900 paise)
        // cgst = 450, sgst = 450
        // Total = 189 (18900 paise)
        assertEquals(450L, result.cgstPaise)
        assertEquals(450L, result.sgstPaise)
        assertEquals(900L, result.totalTaxPaise)
        assertEquals(18900L, result.totalPaise)
    }

    @Test
    fun calculateLineTotal_negativeRate_throwsException() {
        assertThrows(IllegalArgumentException::class.java) {
            PurchaseCalculator.calculateLineTotal(1, -100L, 0L, "NONE", 0)
        }
    }

    @Test
    fun calculateLineTotal_highDiscount_throwsException() {
        assertThrows(IllegalArgumentException::class.java) {
            PurchaseCalculator.calculateLineTotal(
                quantity = 1,
                ratePaise = 100L,
                discountPaise = 200L,
                taxType = "GST",
                taxPercent = 5
            )
        }
    }

    @Test
    fun calculatePurchaseTotal_multipleLines_calculatesCorrectly() {
        val line1 = PurchaseLine(
            quantity = 2,
            ratePaise = 10000L,
            discountPaise = 0L,
            cgstPaise = 500L,
            sgstPaise = 500L
        )
        val line2 = PurchaseLine(
            quantity = 1,
            ratePaise = 5000L,
            discountPaise = 1000L,
            cgstPaise = 100L,
            sgstPaise = 100L
        )

        val result = PurchaseCalculator.calculatePurchaseTotal(listOf(line1, line2), 0L)

        // Subtotal = 25000
        // Discount = 1000
        // Tax = 1200
        // Total = 24000 + 1200 = 25200
        assertEquals(25000L, result.subtotalPaise)
        assertEquals(1000L, result.discountPaise)
        assertEquals(1200L, result.taxPaise)
        assertEquals(25200L, result.totalPaise)
    }

    @Test
    fun calculatePurchaseTotal_highDiscount_throwsException() {
        val line1 = PurchaseLine(
            quantity = 1,
            ratePaise = 100L,
            discountPaise = 0L,
            cgstPaise = 0L,
            sgstPaise = 0L
        )
        assertThrows(IllegalArgumentException::class.java) {
            PurchaseCalculator.calculatePurchaseTotal(listOf(line1), 200L)
        }
    }
}
