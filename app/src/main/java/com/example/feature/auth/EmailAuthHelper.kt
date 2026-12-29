package com.example.feature.auth

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

private const val EMAIL_AUTH_TAG = "EmailAuth"
private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

sealed interface EmailAuthResult {
    data object Success : EmailAuthResult
    data class Error(val message: String) : EmailAuthResult
}

object EmailAuthHelper {

    fun validateInputs(email: String, password: String, isSignUp: Boolean): String? {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty()) return "Please enter your email address."
        if (!EMAIL_REGEX.matches(trimmedEmail)) return "Please enter a valid email address."
        if (password.isEmpty()) return "Please enter your password."
        if (isSignUp && password.length < 6) return "Password must be at least 6 characters."
        return null
    }

    suspend fun signInWithEmail(email: String, password: String): EmailAuthResult {
        validateInputs(email, password, isSignUp = false)?.let {
            return EmailAuthResult.Error(it)
        }
        return try {
            Firebase.auth.signInWithEmailAndPassword(email.trim(), password).await()
            EmailAuthResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(EMAIL_AUTH_TAG, "Email sign-in failed", e)
            EmailAuthResult.Error(mapFirebaseAuthError(e))
        }
    }

    suspend fun registerWithEmail(email: String, password: String): EmailAuthResult {
        validateInputs(email, password, isSignUp = true)?.let {
            return EmailAuthResult.Error(it)
        }
        return try {
            Firebase.auth.createUserWithEmailAndPassword(email.trim(), password).await()
            EmailAuthResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(EMAIL_AUTH_TAG, "Email registration failed", e)
            EmailAuthResult.Error(mapFirebaseAuthError(e))
        }
    }

    suspend fun sendPasswordReset(email: String): EmailAuthResult {
        val trimmed = email.trim()
        if (trimmed.isEmpty() || !EMAIL_REGEX.matches(trimmed)) {
            return EmailAuthResult.Error("Enter a valid email address to reset your password.")
        }
        return try {
            Firebase.auth.sendPasswordResetEmail(trimmed).await()
            EmailAuthResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(EMAIL_AUTH_TAG, "Password reset failed", e)
            EmailAuthResult.Error(mapFirebaseAuthError(e))
        }
    }

    private fun mapFirebaseAuthError(e: Exception): String {
        val authEx = generateSequence(e as Throwable?) { it.cause }
            .filterIsInstance<FirebaseAuthException>()
            .firstOrNull()
        val code = authEx?.errorCode.orEmpty()
        val raw = e.localizedMessage.orEmpty()
        return when {
            code == "ERROR_OPERATION_NOT_ALLOWED" || raw.contains("operation is not allowed", true) ->
                "Email/password sign-in is not currently enabled on this Firebase project. Please use Continue with Google or enable Email/Password in Firebase Authentication."
            code == "ERROR_EMAIL_ALREADY_IN_USE" ->
                "An account with this email already exists. Switch to Sign In instead."
            code == "ERROR_INVALID_CREDENTIAL" || code == "ERROR_WRONG_PASSWORD" || code == "ERROR_USER_NOT_FOUND" ->
                "Incorrect email or password. Please check your credentials and try again."
            code == "ERROR_WEAK_PASSWORD" ->
                "Please choose a stronger password (at least 6 characters)."
            code == "ERROR_INVALID_EMAIL" ->
                "That email address does not look valid."
            code == "ERROR_TOO_MANY_REQUESTS" ->
                "Too many attempts. Please wait a moment and try again."
            code == "ERROR_NETWORK_REQUEST_FAILED" ->
                "Network unavailable. Check your connection and try again."
            else -> raw.ifBlank { "Authentication failed. Please try again." }
        }
    }
}
