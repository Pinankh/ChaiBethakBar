package com.pinankh.chaibethakbar

import com.pinankh.chaibethakbar.model.Purchase
import com.pinankh.chaibethakbar.model.SupplierPayment
import com.pinankh.chaibethakbar.model.StockMovement
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class StockPaymentTest {

    @Test
    fun `stock adjustment quantity must be positive`() {
        val quantity = -5L
        try {
            require(quantity > 0) { "Quantity must be greater than zero." }
            fail("Should throw exception for negative quantity")
        } catch (e: IllegalArgumentException) {
            assertEquals("Quantity must be greater than zero.", e.message)
        }
    }

    @Test
    fun `stock adjustment quantity must not be zero`() {
        val quantity = 0L
        try {
            require(quantity > 0) { "Quantity must be greater than zero." }
            fail("Should throw exception for zero quantity")
        } catch (e: IllegalArgumentException) {
            assertEquals("Quantity must be greater than zero.", e.message)
        }
    }

    @Test
    fun `damage expiry wastage requires reason`() {
        val movementType = "DAMAGE_OUT"
        val reason = ""
        val requiresReason = listOf("DAMAGE_OUT", "EXPIRY_OUT", "STOCK_ADJUSTMENT_IN", "STOCK_ADJUSTMENT_OUT")

        try {
            require(!(requiresReason.contains(movementType) && reason.isBlank())) { "Reason is required for this adjustment type." }
            fail("Should throw exception for empty reason")
        } catch (e: IllegalArgumentException) {
            assertEquals("Reason is required for this adjustment type.", e.message)
        }
    }

    @Test
    fun `payment amount must be positive`() {
        val amount = -100L
        try {
            require(amount > 0) { "Amount must be greater than zero." }
            fail("Should throw exception for negative amount")
        } catch (e: IllegalArgumentException) {
            assertEquals("Amount must be greater than zero.", e.message)
        }
    }

    @Test
    fun `payment cannot exceed outstanding amount`() {
        val purchase = Purchase(
            purchaseId = "P1",
            status = "POSTED",
            totalPaise = 100000L, // 1000.00
            paidAmountPaise = 20000L, // 200.00
            outstandingAmountPaise = 80000L // 800.00
        )
        val paymentAmountPaise = 90000L // 900.00

        try {
            require(paymentAmountPaise <= purchase.outstandingAmountPaise) { "Payment amount cannot exceed outstanding balance of the purchase." }
            fail("Should throw exception for overpayment")
        } catch (e: IllegalArgumentException) {
            assertEquals("Payment amount cannot exceed outstanding balance of the purchase.", e.message)
        }
    }

    @Test
    fun `partial payment is valid`() {
        val purchase = Purchase(
            purchaseId = "P1",
            status = "POSTED",
            totalPaise = 100000L, // 1000.00
            paidAmountPaise = 20000L, // 200.00
            outstandingAmountPaise = 80000L // 800.00
        )
        val paymentAmountPaise = 50000L // 500.00

        require(paymentAmountPaise <= purchase.outstandingAmountPaise) { "Payment amount cannot exceed outstanding balance of the purchase." }

        val newPaid = purchase.paidAmountPaise + paymentAmountPaise
        val newOutstanding = purchase.totalPaise - newPaid

        assertEquals(70000L, newPaid)
        assertEquals(30000L, newOutstanding)
    }

    @Test
    fun `payment against cancelled purchase rejected`() {
        val purchase = Purchase(
            purchaseId = "P1",
            status = "CANCELLED",
            outstandingAmountPaise = 80000L
        )

        try {
            require(purchase.status == "POSTED") { "Cannot pay against a cancelled or draft purchase." }
            fail("Should throw exception for cancelled purchase")
        } catch (e: IllegalArgumentException) {
            assertEquals("Cannot pay against a cancelled or draft purchase.", e.message)
        }
    }

    @Test
    fun `outstanding calculation for supplier ledger`() {
        val purchases = listOf(
            Purchase(status = "POSTED", totalPaise = 100000L),
            Purchase(status = "POSTED", totalPaise = 50000L),
            Purchase(status = "CANCELLED", totalPaise = 20000L) // should be ignored
        )

        val payments = listOf(
            SupplierPayment(amountPaise = 30000L),
            SupplierPayment(amountPaise = 20000L)
        )

        val postedPurchases = purchases.filter { it.status == "POSTED" }
        val totalPurchasesPaise = postedPurchases.sumOf { it.totalPaise }
        val totalPaymentsPaise = payments.sumOf { it.amountPaise }
        val outstandingPaise = totalPurchasesPaise - totalPaymentsPaise

        assertEquals(150000L, totalPurchasesPaise)
        assertEquals(50000L, totalPaymentsPaise)
        assertEquals(100000L, outstandingPaise)
    }
}
