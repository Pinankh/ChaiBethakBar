package com.pinankh.chaibethakbar

import com.pinankh.chaibethakbar.model.*
import com.pinankh.chaibethakbar.util.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class CorporateStatementTest {

    @Test
    fun `test statement opening and closing balance calculation`() {
        val entries = listOf(
            CorporateLedgerEntry(entryId = "e1", entryDate = "2024-09-15", debitPaise = 5000L, creditPaise = 0L),
            CorporateLedgerEntry(entryId = "e2", entryDate = "2024-10-05", debitPaise = 10000L, creditPaise = 0L),
            CorporateLedgerEntry(entryId = "e3", entryDate = "2024-10-10", debitPaise = 0L, creditPaise = 3000L)
        )

        val result = CorporateStatementCalculator.calculateStatement(
            allEntries = entries,
            startDate = "2024-10-01",
            endDate = "2024-10-31"
        )

        assertEquals(5000L, result.openingBalancePaise)
        assertEquals(10000L, result.totalDebitPaise)
        assertEquals(3000L, result.totalCreditPaise)
        assertEquals(12000L, result.closingBalancePaise)
        assertEquals(2, result.periodEntries.size)
        assertEquals(12000L, result.periodEntries.last().runningBalancePaise)
    }

    @Test
    fun `test invoice ageing categorization`() {
        val today = LocalDate.of(2024, 10, 20)
        val invNotDue = CorporateInvoice(invoiceNo = "INV-1", startDate = "2024-10-10", totalPaise = 5000L, paidAmountPaise = 0L, status = "FINALIZED")
        val invOverdue20 = CorporateInvoice(invoiceNo = "INV-2", startDate = "2024-09-20", totalPaise = 8000L, paidAmountPaise = 0L, status = "FINALIZED")

        val ageing = CorporateAgeingCalculator.calculateAgeing(
            invoices = listOf(invNotDue, invOverdue20),
            paymentDueDays = 15,
            currentDate = today
        )

        val notDueBucket = ageing.find { it.category == "Not yet due" }
        val overdue30Bucket = ageing.find { it.category == "1-30 days overdue" }

        assertNotNull(notDueBucket)
        assertNotNull(overdue30Bucket)
        assertEquals(1, notDueBucket?.invoices?.size)
        assertEquals(1, overdue30Bucket?.invoices?.size)
    }

    @Test
    fun `test reconciliation engine consistency check`() {
        val delivery = CorporateDelivery(deliveryId = "d1", status = "CONFIRMED", totalPaise = 2000L)
        val invoice = CorporateInvoice(invoiceId = "inv1", invoiceNo = "001", status = "FINALIZED", totalPaise = 2000L, paidAmountPaise = 2000L, paymentStatus = "PAID", deliveryIds = listOf("d1"))
        val payment = CorporatePayment(paymentId = "p1", amountPaise = 2000L)
        val allocation = CorporatePaymentAllocation(paymentId = "p1", invoiceId = "inv1", allocatedPaise = 2000L)
        val ledger = listOf(
            CorporateLedgerEntry(referenceId = "d1", entryType = "DEBIT_DELIVERY", debitPaise = 2000L),
            CorporateLedgerEntry(referenceId = "inv1", entryType = "INFO_INVOICE", debitPaise = 0L, creditPaise = 0L),
            CorporateLedgerEntry(referenceId = "p1", entryType = "CREDIT_PAYMENT", creditPaise = 2000L)
        )

        val report = CorporateReconciliationEngine.reconcileCustomer(
            deliveries = listOf(delivery),
            invoices = listOf(invoice),
            payments = listOf(payment),
            allocations = listOf(allocation),
            ledger = ledger
        )

        assertTrue(report.isConsistent)
        assertEquals(0, report.discrepancies.count { it.severity == DiscrepancySeverity.ERROR })
    }

    @Test
    fun `test reconciliation engine detects non-zero info invoice and allocation mismatch`() {
        val invoice = CorporateInvoice(invoiceId = "inv1", invoiceNo = "001", status = "FINALIZED", totalPaise = 2000L, paidAmountPaise = 0L, paymentStatus = "UNPAID")
        val payment = CorporatePayment(paymentId = "p1", amountPaise = 1000L)
        val allocation = CorporatePaymentAllocation(paymentId = "p1", invoiceId = "inv1", allocatedPaise = 1500L) // exceeds payment amount 1000
        val ledger = listOf(
            CorporateLedgerEntry(referenceId = "inv1", entryType = "INFO_INVOICE", debitPaise = 100L, creditPaise = 0L) // non-zero debit
        )

        val report = CorporateReconciliationEngine.reconcileCustomer(
            deliveries = emptyList(),
            invoices = listOf(invoice),
            payments = listOf(payment),
            allocations = listOf(allocation),
            ledger = ledger
        )

        assertFalse(report.isConsistent)
        assertTrue(report.discrepancies.any { it.description.contains("non-zero financial values") })
        assertTrue(report.discrepancies.any { it.description.contains("exceed payment amount") })
    }
}
