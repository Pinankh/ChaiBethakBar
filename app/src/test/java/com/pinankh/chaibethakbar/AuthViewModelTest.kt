package com.pinankh.chaibethakbar

import com.pinankh.chaibethakbar.ui.auth.AuthUiState
import org.junit.Assert.*
import org.junit.Test

class AuthViewModelTest {

    @Test
    fun testAuthUiStateDefaults() {
        val state = AuthUiState()
        assertEquals("", state.email)
        assertEquals("", state.password)
        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
        assertFalse(state.showForgotPasswordDialog)
        assertEquals("", state.resetEmail)
        assertNull(state.resetMessage)
        assertFalse(state.isResetSuccess)
        assertFalse(state.isResetLoading)
    }
}
