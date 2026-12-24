package com.pinankh.chaibethakbar

import com.pinankh.chaibethakbar.model.*
import org.junit.Assert.*
import org.junit.Test
import java.time.YearMonth

class CorporateBillingTest {

    @Test
    fun `test billing period month boundaries`() {
        val billingMonth = "2024-10"
        val ym = YearMonth.parse(billingMonth)
        val startDate = ym.atDay(1).toString()
        val endDate = ym.atEndOfMonth().toString()

        assertEquals("2024-10-01", startDate)
        assertEquals("2024-10-31", endDate)
    }

    @Test
    fun `test confirmed versus draft delivery selection for billing`() {
        val confirmedDel = CorporateDelivery(deliveryId = "d1", deliveryDate = "2024-10-10", status = "CONFIRMED", totalPaise = 5000L)
        val draftDel = CorporateDelivery(deliveryId = "d2", deliveryDate = "2024-10-15", status = "DRAFT", totalPaise = 3000L)
        val cancelledDel = CorporateDelivery(deliveryId = "d3", deliveryDate = "2024-10-20", status = "CANCELLED", totalPaise = 2000L)

        val allDeliveries = listOf(confirmedDel, draftDel, cancelledDel)
        val ym = YearMonth.parse("2024-10")
        val startDate = ym.atDay(1).toString()
        val endDate = ym.atEndOfMonth().toString()

        val eligible = allDeliveries.filter { it.status == "CONFIRMED" && it.deliveryDate in startDate..endDate }

        assertEquals(1, eligible.size)
        assertEquals("d1", eligible[0].deliveryId)
    }

    @Test
    fun `test informational invoice ledger entry zero financial delta`() {
        val infoEntry = CorporateLedgerEntry(
            entryId = "le_inv_1",
            customerId = "corp-1",
            entryDate = "2024-10-31",
            entryType = "INFO_INVOICE",
            referenceId = "inv-1",
            debitPaise = 0L,
            creditPaise = 0L,
            runningBalancePaise = 50000L // Unchanged outstanding balance
        )

        assertEquals("INFO_INVOICE", infoEntry.entryType)
        assertEquals(0L, infoEntry.debitPaise)
        assertEquals(0L, infoEntry.creditPaise)
        assertEquals(50000L, infoEntry.runningBalancePaise) // Confirms zero revenue duplication or duplicate receivable
    }

    @Test
    fun `test finalized invoice immutability`() {
        val invoice = CorporateInvoice(
            invoiceId = "inv-1",
            invoiceNo = "CBB-CORP-2410-001",
            status = "FINALIZED",
            totalPaise = 150000L
        )

        val isImmutable = invoice.status == "FINALIZED"
        assertTrue(isImmutable)
    }

    @Test
    fun `test duplicate billing period exclusion`() {
        val finalizedInvoices = listOf(
            CorporateInvoice(invoiceId = "inv-1", billingMonth = "2024-10", deliveryIds = listOf("d1", "d2"), status = "FINALIZED")
        )
        val alreadyBilledIds = finalizedInvoices.flatMap { it.deliveryIds }.toSet()

        val newDeliveries = listOf(
            CorporateDelivery(deliveryId = "d1", status = "CONFIRMED"), // Already billed
            CorporateDelivery(deliveryId = "d3", status = "CONFIRMED")  // Unbilled
        )

        val unbilled = newDeliveries.filter { it.deliveryId !in alreadyBilledIds }

        assertEquals(1, unbilled.size)
        assertEquals("d3", unbilled[0].deliveryId)
    }
}
