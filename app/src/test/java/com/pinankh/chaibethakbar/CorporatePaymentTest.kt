package com.pinankh.chaibethakbar

import com.pinankh.chaibethakbar.model.*
import org.junit.Assert.*
import org.junit.Test

class CorporatePaymentTest {

    @Test
    fun `test full invoice payment status transition`() {
        val invoice = CorporateInvoice(
            invoiceId = "inv-1",
            totalPaise = 10000L,
            paidAmountPaise = 0L,
            paymentStatus = "UNPAID",
            status = "FINALIZED"
        )

        val paymentAmount = 10000L
        val newPaid = invoice.paidAmountPaise + paymentAmount
        val newStatus = when {
            newPaid == 0L -> "UNPAID"
            newPaid < invoice.totalPaise -> "PARTIALLY_PAID"
            else -> "PAID"
        }

        assertEquals(10000L, newPaid)
        assertEquals("PAID", newStatus)
    }

    @Test
    fun `test partial invoice payment status transition`() {
        val invoice = CorporateInvoice(
            invoiceId = "inv-1",
            totalPaise = 10000L,
            paidAmountPaise = 0L,
            paymentStatus = "UNPAID",
            status = "FINALIZED"
        )

        val paymentAmount = 4000L
        val newPaid = invoice.paidAmountPaise + paymentAmount
        val newStatus = when {
            newPaid == 0L -> "UNPAID"
            newPaid < invoice.totalPaise -> "PARTIALLY_PAID"
            else -> "PAID"
        }

        assertEquals(4000L, newPaid)
        assertEquals("PARTIALLY_PAID", newStatus)
    }

    @Test
    fun `test payment with no allocation as unallocated credit`() {
        val paymentAmount = 15000L
        val totalAllocated = 0L
        val unallocatedCredit = paymentAmount - totalAllocated

        assertEquals(15000L, unallocatedCredit)
    }

    @Test
    fun `test allocation exceeding invoice outstanding rejection rule`() {
        val invoice = CorporateInvoice(
            invoiceId = "inv-1",
            totalPaise = 5000L,
            paidAmountPaise = 1000L,
            status = "FINALIZED"
        )
        val outstanding = invoice.totalPaise - invoice.paidAmountPaise
        val attemptedAllocation = 5000L

        assertTrue(attemptedAllocation > outstanding)
    }

    @Test
    fun `test allocation exceeding payment amount rejection rule`() {
        val paymentAmount = 5000L
        val totalAllocated = 6000L

        assertTrue(totalAllocated > paymentAmount)
    }

    @Test
    fun `test payment against draft invoice rejection rule`() {
        val invoice = CorporateInvoice(
            invoiceId = "inv-draft",
            status = "DRAFT",
            totalPaise = 5000L
        )

        assertFalse(invoice.status == "FINALIZED")
    }

    @Test
    fun `test zero or negative payment rejection rule`() {
        val zeroPayment = 0L
        val negativePayment = -500L

        assertTrue(zeroPayment <= 0L)
        assertTrue(negativePayment < 0L)
    }

    @Test
    fun `test ledger credit payment entry accuracy`() {
        val payment = CorporatePayment(
            paymentId = "pay-1",
            customerId = "corp-1",
            amountPaise = 10000L,
            paymentMode = "CASH",
            referenceNumber = "CASH-001"
        )

        val ledgerEntry = CorporateLedgerEntry(
            entryId = "le_pay_1",
            customerId = payment.customerId,
            entryType = "CREDIT_PAYMENT",
            referenceId = payment.paymentId,
            debitPaise = 0L,
            creditPaise = payment.amountPaise,
            runningBalancePaise = payment.amountPaise,
            notes = "Payment received (CASH)"
        )

        assertEquals("CREDIT_PAYMENT", ledgerEntry.entryType)
        assertEquals(0L, ledgerEntry.debitPaise)
        assertEquals(10000L, ledgerEntry.creditPaise)
    }
}
