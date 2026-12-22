package com.pinankh.chaibethakbar.util

fun validateResetEmail(email: String): Result<String> {
    val trimmed = email.trim()
    if (trimmed.isEmpty()) {
        return Result.failure(IllegalArgumentException("Please enter your registered email address."))
    }
    if (!trimmed.contains("@") || !trimmed.contains(".") || trimmed.length < 5) {
        return Result.failure(IllegalArgumentException("Please enter a valid email address."))
    }
    return Result.success(trimmed)
}

fun getGenericPasswordResetSuccessMessage(): String {
    return "If an account exists with this email, a password reset link has been sent."
}
