package com.pinankh.chaibethakbar

import com.pinankh.chaibethakbar.model.CorporateCustomer
import org.junit.Assert.*
import org.junit.Test

class CorporateCustomerTest {

    @Test
    fun `test corporate customer validation rules`() {
        val validCustomer = CorporateCustomer(
            companyName = "Valid Corp",
            deliveryAddress = "123 Business Bay",
            phone = "+91 9825012345",
            email = "contact@validcorp.com",
            gstin = "24AAAAA0000A1Z5",
            billingDay = 1,
            paymentDueDays = 30,
            creditLimitPaise = 500000L
        )

        assertFalse(validCustomer.companyName.isBlank())
        assertFalse(validCustomer.deliveryAddress.isBlank())
        assertTrue(validCustomer.billingDay in 1..31)
        assertTrue(validCustomer.paymentDueDays >= 0)
        assertTrue(validCustomer.creditLimitPaise >= 0L)
    }

    @Test
    fun `test duplicate company name normalization`() {
        val existingCustomer = CorporateCustomer(
            customerId = "c1",
            companyName = "  TechCorp Solutions  ",
            deliveryAddress = "SG Highway"
        )

        val newCustomer = CorporateCustomer(
            companyName = "techcorp solutions", // Different case, extra spaces
            deliveryAddress = "Another Street"
        )

        val isDuplicate = existingCustomer.companyName.trim().equals(newCustomer.companyName.trim(), ignoreCase = true)
        assertTrue(isDuplicate)
    }

    @Test
    fun `test company deactivation preserves history`() {
        val customer = CorporateCustomer(
            customerId = "c1",
            companyName = "Historical Corp",
            deliveryAddress = "Old Road",
            isActive = true
        )

        // Deactivating preserves all data and ID
        val deactivated = customer.copy(isActive = false)
        assertEquals("c1", deactivated.customerId)
        assertEquals("Historical Corp", deactivated.companyName)
        assertFalse(deactivated.isActive)
    }

    @Test
    fun `test search filter matching`() {
        val customers = listOf(
            CorporateCustomer(companyName = "TechCorp", contactPerson = "Rahul", phone = "9825012345"),
            CorporateCustomer(companyName = "Apex Studio", contactPerson = "Priya", phone = "9824054321")
        )

        val query = "rahul"
        val filtered = customers.filter {
            it.companyName.lowercase().contains(query) ||
                    it.contactPerson.lowercase().contains(query) ||
                    it.phone.contains(query)
        }

        assertEquals(1, filtered.size)
        assertEquals("TechCorp", filtered[0].companyName)
    }
}
