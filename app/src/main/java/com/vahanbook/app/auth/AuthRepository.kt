package com.vahanbook.app.auth

import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val firebaseAuth: FirebaseAuth = Firebase.auth
) {
    private val _currentUser = MutableStateFlow(firebaseAuth.currentUser)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        _currentUser.value = auth.currentUser
    }

    init {
        firebaseAuth.addAuthStateListener(authStateListener)
    }

    fun currentUserUid(): String = firebaseAuth.currentUser?.uid.orEmpty()

    fun currentUserEmail(): String = firebaseAuth.currentUser?.email.orEmpty()

    suspend fun signIn(email: String, password: String): Result<FirebaseUser> {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter your email address."))
        }
        if (password.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter your password."))
        }

        return try {
            val authResult = firebaseAuth
                .signInWithEmailAndPassword(trimmedEmail, password)
                .await()
            val user = authResult.user
                ?: return Result.failure(
                    IllegalStateException("Sign-in succeeded, but user session is unavailable.")
                )
            _currentUser.value = user
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(mapAuthException(e, isChangePassword = false))
        }
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> {
        if (currentPassword.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter your current password."))
        }
        if (newPassword.length < 6) {
            return Result.failure(
                IllegalArgumentException("New password must be at least 6 characters.")
            )
        }

        val user = firebaseAuth.currentUser
            ?: return Result.failure(
                IllegalStateException("Your session has expired. Please sign in again.")
            )
        val email = user.email
            ?: return Result.failure(
                IllegalStateException("Account email is unavailable for re-authentication.")
            )

        return try {
            val credential = EmailAuthProvider.getCredential(email, currentPassword)
            user.reauthenticate(credential).await()
            user.updatePassword(newPassword).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(mapAuthException(e, isChangePassword = true))
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter your email address."))
        }

        return try {
            firebaseAuth.sendPasswordResetEmail(trimmedEmail).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(mapAuthException(e, isChangePassword = false))
        }
    }

    fun signOut() {
        firebaseAuth.signOut()
        _currentUser.value = null
    }

    private fun mapAuthException(
        throwable: Throwable,
        isChangePassword: Boolean
    ): Throwable {
        val message = when (throwable) {
            is FirebaseAuthWeakPasswordException ->
                "Password is too weak. Please use at least 6 characters."

            is FirebaseAuthInvalidCredentialsException -> {
                when (throwable.errorCode) {
                    "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
                    "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
                        if (isChangePassword) {
                            "Current password is incorrect."
                        } else {
                            "Incorrect email or password."
                        }
                    else ->
                        if (isChangePassword) {
                            "Current password could not be verified."
                        } else {
                            "Invalid email or password."
                        }
                }
            }

            is FirebaseAuthInvalidUserException -> {
                when (throwable.errorCode) {
                    "ERROR_USER_DISABLED" ->
                        "This partner account has been disabled."
                    "ERROR_USER_NOT_FOUND" ->
                        "No partner account found for this email."
                    else ->
                        "Account not found or no longer active."
                }
            }

            is FirebaseAuthRecentLoginRequiredException ->
                "Please sign out and sign in again before changing your password."

            is FirebaseTooManyRequestsException ->
                "Too many attempts. Please wait a moment and try again."

            is FirebaseNetworkException ->
                "Network error. Check your internet connection and try again."

            is FirebaseAuthException -> {
                when (throwable.errorCode) {
                    "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
                    "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
                        if (isChangePassword) {
                            "Current password is incorrect."
                        } else {
                            "Incorrect email or password."
                        }
                    "ERROR_USER_NOT_FOUND" -> "No partner account found for this email."
                    "ERROR_WEAK_PASSWORD" -> "Password must be at least 6 characters."
                    "ERROR_NETWORK_REQUEST_FAILED" ->
                        "Network error. Check your internet connection and try again."
                    else -> throwable.localizedMessage ?: "Authentication failed. Please try again."
                }
            }

            else -> throwable.localizedMessage ?: "Authentication failed. Please try again."
        }
        return IllegalStateException(message, throwable)
    }
}
