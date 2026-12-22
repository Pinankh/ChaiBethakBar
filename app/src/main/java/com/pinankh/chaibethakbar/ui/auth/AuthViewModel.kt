package com.pinankh.chaibethakbar.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.pinankh.chaibethakbar.util.getGenericPasswordResetSuccessMessage
import com.pinankh.chaibethakbar.util.validateResetEmail
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val showForgotPasswordDialog: Boolean = false,
    val resetEmail: String = "",
    val resetMessage: String? = null,
    val isResetSuccess: Boolean = false,
    val isResetLoading: Boolean = false
)

class AuthViewModel(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun updateEmail(email: String) {
        _uiState.update { it.copy(email = email, errorMessage = null) }
    }

    fun updatePassword(password: String) {
        _uiState.update { it.copy(password = password, errorMessage = null) }
    }

    fun updateResetEmail(email: String) {
        _uiState.update { it.copy(resetEmail = email, resetMessage = null, isResetSuccess = false) }
    }

    fun showForgotPasswordDialog(show: Boolean) {
        _uiState.update { it.copy(showForgotPasswordDialog = show, resetMessage = null, isResetSuccess = false, resetEmail = "") }
    }

    fun signIn(onSuccess: () -> Unit) {
        val currentState = _uiState.value
        if (currentState.email.isBlank() || currentState.password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter both email and password") }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                auth.signInWithEmailAndPassword(currentState.email.trim(), currentState.password).await()
                _uiState.update { it.copy(isLoading = false) }
                onSuccess()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Authentication failed"
                    )
                }
            }
        }
    }

    fun sendPasswordReset() {
        val currentState = _uiState.value
        val validation = validateResetEmail(currentState.resetEmail)
        if (validation.isFailure) {
            _uiState.update {
                it.copy(
                    resetMessage = validation.exceptionOrNull()?.localizedMessage ?: "Invalid email",
                    isResetSuccess = false
                )
            }
            return
        }

        _uiState.update { it.copy(isResetLoading = true, resetMessage = null, isResetSuccess = false) }
        viewModelScope.launch {
            try {
                auth.sendPasswordResetEmail(currentState.resetEmail.trim()).await()
                _uiState.update {
                    it.copy(
                        isResetLoading = false,
                        isResetSuccess = true,
                        resetMessage = getGenericPasswordResetSuccessMessage()
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isResetLoading = false)
                }
                val errStr = e.localizedMessage ?: "Failed to send reset email"
                if (errStr.contains("no user record", ignoreCase = true) ||
                    errStr.contains("user-not-found", ignoreCase = true) ||
                    errStr.contains("INVALID_EMAIL", ignoreCase = true)) {
                    _uiState.update {
                        it.copy(
                            isResetSuccess = true,
                            resetMessage = getGenericPasswordResetSuccessMessage()
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isResetSuccess = false,
                            resetMessage = errStr
                        )
                    }
                }
            }
        }
    }
}
