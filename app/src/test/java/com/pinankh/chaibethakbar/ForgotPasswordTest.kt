package com.pinankh.chaibethakbar

import com.pinankh.chaibethakbar.util.getGenericPasswordResetSuccessMessage
import com.pinankh.chaibethakbar.util.validateResetEmail
import org.junit.Assert.*
import org.junit.Test

class ForgotPasswordTest {

    @Test
    fun testValidEmailValidation() {
        val result = validateResetEmail("owner@chaibethakbar.com")
        assertTrue(result.isSuccess)
        assertEquals("owner@chaibethakbar.com", result.getOrNull())
    }

    @Test
    fun testBlankEmailValidation() {
        val result = validateResetEmail("   ")
        assertTrue(result.isFailure)
        assertEquals("Please enter your registered email address.", result.exceptionOrNull()?.message)
    }

    @Test
    fun testInvalidEmailFormatValidation() {
        // Missing dot or @
        val result1 = validateResetEmail("ownerchaibethakbar.com")
        assertTrue(result1.isFailure)

        val result2 = validateResetEmail("owner@chaibethakbar")
        assertTrue(result2.isFailure)

        val result3 = validateResetEmail("ab")
        assertTrue(result3.isFailure)
    }

    @Test
    fun testGenericSuccessMessageSecurity() {
        val message = getGenericPasswordResetSuccessMessage()
        assertEquals(
            "If an account exists with this email, a password reset link has been sent.",
            message
        )
        // Ensures no disclosure of whether an email address is registered
        assertTrue(message.contains("If an account exists"))
        assertFalse(message.contains("user not found", ignoreCase = true))
        assertFalse(message.contains("email not registered", ignoreCase = true))
    }
}
