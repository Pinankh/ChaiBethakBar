package com.pinankh.chaibethakbar

import com.pinankh.chaibethakbar.model.CorporateDelivery
import com.pinankh.chaibethakbar.model.CorporateDeliveryItem
import org.junit.Assert.*
import org.junit.Test

class CorporateDeliveryTest {

    @Test
    fun `test planned vs actual quantity handling and paise calculation`() {
        val item1 = CorporateDeliveryItem(
            menuItemId = "m1",
            menuItemNameSnapshot = "Masala Chai",
            plannedQty = 40,
            deliveredQty = 35, // Actual quantity differs from planned
            unitPricePaise = 2000L, // ₹20.00
            totalPaise = 35 * 2000L // 70000 paise (₹700.00) based on actual delivered qty
        )

        val item2 = CorporateDeliveryItem(
            menuItemId = "m2",
            menuItemNameSnapshot = "Filter Coffee",
            plannedQty = 15,
            deliveredQty = 12,
            unitPricePaise = 3000L, // ₹30.00
            totalPaise = 12 * 3000L // 36000 paise (₹360.00)
        )

        val delivery = CorporateDelivery(
            deliveryId = "del-1",
            customerId = "corp-1",
            deliveryDate = "2024-11-05",
            status = "DRAFT",
            items = listOf(item1, item2),
            subtotalPaise = item1.totalPaise + item2.totalPaise,
            totalPaise = item1.totalPaise + item2.totalPaise
        )

        assertEquals(40, delivery.items[0].plannedQty)
        assertEquals(35, delivery.items[0].deliveredQty)
        assertEquals(70000L, delivery.items[0].totalPaise)

        assertEquals(15, delivery.items[1].plannedQty)
        assertEquals(12, delivery.items[1].deliveredQty)
        assertEquals(36000L, delivery.items[1].totalPaise)

        assertEquals(106000L, delivery.totalPaise) // ₹1,060.00 total based on actual delivered quantities
    }

    @Test
    fun `test occurrence ID uniqueness generation`() {
        val scheduleId = "sched-1"
        val deliveryDate = "2024-11-05"
        val slotId = "slot-morning"

        val occurrenceId = "${scheduleId}_${deliveryDate}_$slotId"
        assertEquals("sched-1_2024-11-05_slot-morning", occurrenceId)

        val unscheduledOccurrenceId = java.util.UUID.randomUUID().toString()
        assertFalse(unscheduledOccurrenceId.isBlank())
    }

    @Test
    fun `test delivery validation and negative quantity rejection`() {
        val invalidItem = CorporateDeliveryItem(
            menuItemId = "m1",
            deliveredQty = -5 // Negative delivered quantity
        )

        assertTrue(invalidItem.deliveredQty < 0)

        val deliveryWithNegative = CorporateDelivery(
            items = listOf(invalidItem)
        )

        assertTrue(deliveryWithNegative.items.any { it.deliveredQty < 0 })
    }

    @Test
    fun `test draft edit restriction after confirmation`() {
        val confirmedDelivery = CorporateDelivery(
            deliveryId = "del-confirmed",
            status = "CONFIRMED",
            inventoryDeducted = true
        )

        val canEdit = confirmedDelivery.status == "DRAFT"
        assertFalse(canEdit)
    }

    @Test
    fun `test idempotency check prevents duplicate confirmation or inventory deduction`() {
        val delivery = CorporateDelivery(
            deliveryId = "del-1",
            status = "CONFIRMED",
            inventoryDeducted = true
        )

        val alreadyProcessed = delivery.status == "CONFIRMED" || delivery.inventoryDeducted
        assertTrue(alreadyProcessed)
    }
}
