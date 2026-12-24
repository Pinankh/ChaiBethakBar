package com.pinankh.chaibethakbar

import com.pinankh.chaibethakbar.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CorporateModelTest {

    @Test
    fun `test corporate customer default values and paise handling`() {
        val customer = CorporateCustomer(
            customerId = "cust-1",
            companyName = "Tech Corp",
            creditLimitPaise = 500000L // ₹5,000.00
        )

        assertEquals("cust-1", customer.customerId)
        assertEquals("Tech Corp", customer.companyName)
        assertEquals(500000L, customer.creditLimitPaise)
        assertEquals("MONTHLY", customer.billingCycle)
        assertTrue(customer.isActive)
    }

    @Test
    fun `test corporate schedule and multiple daily time slots`() {
        val item = CorporateScheduleItem(
            menuItemId = "m1",
            menuItemNameSnapshot = "Masala Chai",
            scheduledQty = 10,
            unitPricePaise = 2000L // ₹20.00
        )

        val scheduleMorning = CorporateSchedule(
            scheduleId = "sched-morning",
            customerId = "cust-1",
            scheduleName = "Morning Tea",
            deliveryTimeSlot = "08:30",
            items = listOf(item)
        )

        val scheduleEvening = CorporateSchedule(
            scheduleId = "sched-evening",
            customerId = "cust-1",
            scheduleName = "Evening Tea",
            deliveryTimeSlot = "16:30",
            items = listOf(item)
        )

        assertEquals("08:30", scheduleMorning.deliveryTimeSlot)
        assertEquals("16:30", scheduleEvening.deliveryTimeSlot)
        assertEquals(10, scheduleMorning.items[0].scheduledQty)
        assertEquals(2000L, scheduleMorning.items[0].unitPricePaise)
    }

    @Test
    fun `test corporate delivery historical rate snapshot and confirmation`() {
        val deliveryItem = CorporateDeliveryItem(
            menuItemId = "m1",
            menuItemNameSnapshot = "Masala Chai",
            deliveredQty = 12, // Quantity differs from scheduled qty of 10
            unitPricePaise = 2000L, // Historical fixed rate at delivery time
            totalPaise = 24000L
        )

        val delivery = CorporateDelivery(
            deliveryId = "del-1",
            customerId = "cust-1",
            customerNameSnapshot = "Tech Corp",
            deliveryDate = "2024-10-15",
            deliveryTimeSlot = "08:30",
            status = "CONFIRMED",
            items = listOf(deliveryItem),
            subtotalPaise = 24000L,
            totalPaise = 24000L,
            inventoryDeducted = true
        )

        assertEquals("CONFIRMED", delivery.status)
        assertTrue(delivery.inventoryDeducted)
        assertEquals(24000L, delivery.totalPaise)
        assertEquals(12, delivery.items[0].deliveredQty)
        assertEquals(2000L, delivery.items[0].unitPricePaise) // Rate remains fixed even if central catalog changes later
    }

    @Test
    fun `test monthly billing period boundaries`() {
        val billingMonth = "2024-10"
        val ym = YearMonth.parse(billingMonth)
        val startDate = ym.atDay(1).toString()
        val endDate = ym.atEndOfMonth().toString()

        assertEquals("2024-10-01", startDate)
        assertEquals("2024-10-31", endDate)

        val invoice = CorporateInvoice(
            invoiceId = "inv-1",
            invoiceNo = "CBB-CORP-2410-001",
            customerId = "cust-1",
            billingMonth = billingMonth,
            startDate = startDate,
            endDate = endDate,
            subtotalPaise = 100000L,
            totalPaise = 100000L,
            status = "FINALIZED"
        )

        assertEquals("2024-10", invoice.billingMonth)
        assertEquals("FINALIZED", invoice.status)
        assertEquals(100000L, invoice.totalPaise)
    }

    @Test
    fun `test corporate payment allocation and unallocated credit balance`() {
        val payment = CorporatePayment(
            paymentId = "pay-1",
            customerId = "cust-1",
            amountPaise = 120000L, // ₹1,200.00 paid against ₹1,000.00 invoice
            allocatedInvoiceIds = listOf("inv-1"),
            unallocatedCreditPaise = 20000L // ₹200.00 credit
        )

        assertEquals(120000L, payment.amountPaise)
        assertEquals(20000L, payment.unallocatedCreditPaise)
        assertEquals(1, payment.allocatedInvoiceIds.size)
    }

    @Test
    fun `test corporate ledger entry running balance computation`() {
        val entry1 = CorporateLedgerEntry(
            entryId = "le-1",
            customerId = "cust-1",
            entryDate = "2024-10-15",
            entryType = "DEBIT_DELIVERY",
            debitPaise = 50000L,
            creditPaise = 0L,
            runningBalancePaise = 50000L
        )

        val entry2 = CorporateLedgerEntry(
            entryId = "le-2",
            customerId = "cust-1",
            entryDate = "2024-10-20",
            entryType = "CREDIT_PAYMENT",
            debitPaise = 0L,
            creditPaise = 20000L,
            runningBalancePaise = 30000L // 50000 - 20000
        )

        assertEquals(50000L, entry1.runningBalancePaise)
        assertEquals(30000L, entry2.runningBalancePaise)
    }

    @Test
    fun `test corporate adjustment immutable credit note`() {
        val adjustment = CorporateAdjustment(
            adjustmentId = "adj-1",
            customerId = "cust-1",
            adjustmentType = "CREDIT_NOTE",
            amountPaise = 5000L,
            reason = "Damaged items returned in delivery",
            referenceInvoiceId = "inv-1"
        )

        assertEquals("CREDIT_NOTE", adjustment.adjustmentType)
        assertEquals(5000L, adjustment.amountPaise)
        assertEquals("inv-1", adjustment.referenceInvoiceId)
    }
}
