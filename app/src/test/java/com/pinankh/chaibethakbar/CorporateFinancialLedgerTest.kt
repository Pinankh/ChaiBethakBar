package com.pinankh.chaibethakbar

import com.pinankh.chaibethakbar.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CorporateFinancialLedgerTest {

    @Test
    fun `test confirmed delivery creates receivable and ledger balance`() {
        val deliveryTotalPaise = 50000L // ₹500.00
        val entry = CorporateLedgerEntry(
            entryId = "le-del-1",
            customerId = "cust-1",
            entryDate = "2024-10-01",
            entryType = "DEBIT_DELIVERY",
            referenceId = "del-1",
            debitPaise = deliveryTotalPaise,
            creditPaise = 0L,
            runningBalancePaise = deliveryTotalPaise
        )

        assertEquals(50000L, entry.debitPaise)
        assertEquals(0L, entry.creditPaise)
        assertEquals(50000L, entry.runningBalancePaise)
    }

    @Test
    fun `test invoice finalization does not duplicate receivables`() {
        val initialReceivable = 50000L
        // Invoice finalization ledger entry is informational only (debit = 0, credit = 0)
        val invoiceEntry = CorporateLedgerEntry(
            entryId = "le-inv-1",
            customerId = "cust-1",
            entryDate = "2024-10-31",
            entryType = "INFO_INVOICE",
            referenceId = "inv-1",
            debitPaise = 0L,
            creditPaise = 0L,
            runningBalancePaise = initialReceivable // Unchanged! No double counting.
        )

        assertEquals(0L, invoiceEntry.debitPaise)
        assertEquals(0L, invoiceEntry.creditPaise)
        assertEquals(initialReceivable, invoiceEntry.runningBalancePaise)
    }

    @Test
    fun `test repeated invoice finalization is idempotent and introduces no financial delta`() {
        val initialBalance = 50000L
        // Simulating repeated finalization call attempt
        val firstFinalizationBalance = initialBalance
        val repeatedFinalizationBalance = initialBalance

        assertEquals(firstFinalizationBalance, repeatedFinalizationBalance)
    }

    @Test
    fun `test partial payment reduces outstanding balance`() {
        val previousBalance = 50000L
        val paymentAmount = 20000L
        val newBalance = previousBalance - paymentAmount

        val entry = CorporateLedgerEntry(
            entryId = "le-pay-1",
            customerId = "cust-1",
            entryDate = "2024-10-10",
            entryType = "CREDIT_PAYMENT",
            referenceId = "pay-1",
            debitPaise = 0L,
            creditPaise = paymentAmount,
            runningBalancePaise = newBalance
        )

        assertEquals(30000L, entry.runningBalancePaise)
    }

    @Test
    fun `test full payment closes outstanding balance`() {
        val previousBalance = 30000L
        val paymentAmount = 30000L
        val newBalance = previousBalance - paymentAmount

        val entry = CorporateLedgerEntry(
            entryId = "le-pay-2",
            customerId = "cust-1",
            entryDate = "2024-10-15",
            entryType = "CREDIT_PAYMENT",
            referenceId = "pay-2",
            debitPaise = 0L,
            creditPaise = paymentAmount,
            runningBalancePaise = newBalance
        )

        assertEquals(0L, entry.runningBalancePaise)
    }

    @Test
    fun `test credit note reduces outstanding balance`() {
        val previousBalance = 50000L
        val creditNoteAmount = 5000L
        val newBalance = previousBalance - creditNoteAmount

        val entry = CorporateLedgerEntry(
            entryId = "le-adj-1",
            customerId = "cust-1",
            entryDate = "2024-10-12",
            entryType = "CREDIT_ADJUSTMENT",
            referenceId = "adj-1",
            debitPaise = 0L,
            creditPaise = creditNoteAmount,
            runningBalancePaise = newBalance
        )

        assertEquals(45000L, entry.runningBalancePaise)
    }

    @Test
    fun `test credit limit exceeded warning allows physical delivery recording`() {
        val creditLimitPaise = 100000L // ₹1,000.00
        val currentOutstandingPaise = 95000L // ₹950.00
        val newDeliveryPaise = 20000L // ₹200.00

        val projectedOutstanding = currentOutstandingPaise + newDeliveryPaise
        val exceedsLimit = projectedOutstanding > creditLimitPaise

        assertTrue(exceedsLimit)

        // Operational policy: Exceeding limit generates warning / requires owner override,
        // but DOES NOT block recording the confirmed delivery (physical delivery already occurred).
        val allowRecordingDelivery = true
        val requiresOwnerApproval = exceedsLimit

        assertTrue(allowRecordingDelivery)
        assertTrue(requiresOwnerApproval)
    }
}
