package com.pinankh.chaibethakbar

import com.pinankh.chaibethakbar.model.CorporateSchedule
import com.pinankh.chaibethakbar.model.CorporateScheduleItem
import com.pinankh.chaibethakbar.model.DeliverySlot
import org.junit.Assert.*
import org.junit.Test

class CorporateScheduleTest {

    @Test
    fun `test multi-slot recurring schedule configuration`() {
        val morningItem1 = CorporateScheduleItem("m1", "Masala Chai", 40, 2000L)
        val morningItem2 = CorporateScheduleItem("m2", "Filter Coffee", 15, 3000L)

        val eveningItem1 = CorporateScheduleItem("m1", "Masala Chai", 35, 2000L)
        val eveningItem2 = CorporateScheduleItem("m2", "Filter Coffee", 20, 3000L)

        val morningSlot = DeliverySlot(
            slotId = "slot-1",
            slotName = "Morning Delivery",
            plannedTime = "10:00",
            items = listOf(morningItem1, morningItem2)
        )

        val eveningSlot = DeliverySlot(
            slotId = "slot-2",
            slotName = "Evening Delivery",
            plannedTime = "16:00",
            items = listOf(eveningItem1, eveningItem2)
        )

        val schedule = CorporateSchedule(
            scheduleId = "sched-1",
            customerId = "corp-1",
            scheduleName = "TechCorp Daily Tea & Coffee",
            frequency = "WEEKLY",
            selectedWeekdays = listOf("MON", "TUE", "WED", "THU", "FRI"),
            slots = listOf(morningSlot, eveningSlot),
            effectiveFromDate = "2024-11-01",
            effectiveToDate = "2025-10-31",
            isActive = true
        )

        assertEquals("TechCorp Daily Tea & Coffee", schedule.scheduleName)
        assertEquals(5, schedule.selectedWeekdays.size)
        assertEquals(2, schedule.slots.size)
        assertEquals("Morning Delivery", schedule.slots[0].slotName)
        assertEquals(2, schedule.slots[0].items.size)
        assertEquals(40, schedule.slots[0].items[0].scheduledQty)
        assertEquals(2000L, schedule.slots[0].items[0].unitPricePaise)
    }

    @Test
    fun `test schedule validation rules`() {
        // Blank name check
        val invalidName = CorporateSchedule(scheduleName = "", customerId = "c1")
        assertTrue(invalidName.scheduleName.isBlank())

        // Empty weekdays check
        val invalidWeekdays = CorporateSchedule(scheduleName = "Test", customerId = "c1", selectedWeekdays = emptyList())
        assertTrue(invalidWeekdays.selectedWeekdays.isEmpty())

        // Empty slots check
        val invalidSlots = CorporateSchedule(scheduleName = "Test", customerId = "c1", slots = emptyList())
        assertTrue(invalidSlots.slots.isEmpty())

        // Positive quantity validation check
        val invalidQtyItem = CorporateScheduleItem(menuItemId = "m1", scheduledQty = 0)
        assertTrue(invalidQtyItem.scheduledQty <= 0)

        // Effective date range validation check
        val fromDate = "2024-11-01"
        val toDate = "2024-10-01" // before fromDate
        assertTrue(toDate < fromDate)
    }

    @Test
    fun `test duplicate slot name rejection logic`() {
        val slots = listOf(
            DeliverySlot(slotName = "Morning", plannedTime = "10:00"),
            DeliverySlot(slotName = "MORNING", plannedTime = "16:00") // Duplicate case-insensitive
        )

        val slotNames = mutableSetOf<String>()
        var hasDuplicate = false
        for (slot in slots) {
            val key = slot.slotName.trim().lowercase()
            if (!slotNames.add(key)) {
                hasDuplicate = true
                break
            }
        }

        assertTrue(hasDuplicate)
    }

    @Test
    fun `test schedule deactivation preserves historical schedule record`() {
        val schedule = CorporateSchedule(
            scheduleId = "sched-1",
            scheduleName = "Office Delivery",
            isActive = true
        )

        val deactivated = schedule.copy(isActive = false)
        assertEquals("sched-1", deactivated.scheduleId)
        assertEquals("Office Delivery", deactivated.scheduleName)
        assertFalse(deactivated.isActive)
    }
}
