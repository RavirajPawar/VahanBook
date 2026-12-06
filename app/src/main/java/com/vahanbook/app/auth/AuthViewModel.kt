package com.vahanbook.app.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val isAuthenticated: Boolean = false,
    val isUnlocked: Boolean = false,
    val userEmail: String? = null,
    val errorMessage: String? = null,
    val statusMessage: String? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val initialUser = authRepository.currentUser.value

    private val _uiState = MutableStateFlow(
        AuthUiState(
            isAuthenticated = initialUser != null,
            isUnlocked = false,
            userEmail = initialUser?.email
        )
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.currentUser.collect { user ->
                _uiState.update { current ->
                    if (user == null) {
                        current.copy(
                            isAuthenticated = false,
                            isUnlocked = false,
                            userEmail = null
                        )
                    } else {
                        current.copy(
                            isAuthenticated = true,
                            userEmail = user.email
                        )
                    }
                }
            }
        }
    }

    fun signIn(email: String, password: String) {
        if (_uiState.value.isLoading) return

        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
                statusMessage = null
            )
        }

        viewModelScope.launch {
            authRepository.signIn(email, password)
                .onSuccess { user ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isAuthenticated = true,
                            isUnlocked = true,
                            userEmail = user.email,
                            errorMessage = null,
                            statusMessage = null
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Unable to sign in. Please try again."
                        )
                    }
                }
        }
    }

    fun changePassword(currentPassword: String, newPassword: String) {
        if (_uiState.value.isLoading) return

        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
                statusMessage = null
            )
        }

        viewModelScope.launch {
            authRepository.changePassword(currentPassword, newPassword)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = null,
                            statusMessage = "Password updated successfully."
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message
                                ?: "Failed to update password. Please try again."
                        )
                    }
                }
        }
    }

    fun sendPasswordReset(email: String) {
        if (_uiState.value.isLoading) return

        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
                statusMessage = null
            )
        }

        viewModelScope.launch {
            val trimmedEmail = email.trim()
            authRepository.sendPasswordReset(trimmedEmail)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = null,
                            statusMessage = "Password reset link sent to $trimmedEmail."
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message
                                ?: "Unable to send password reset email."
                        )
                    }
                }
        }
    }

    fun onBiometricUnlocked() {
        _uiState.update {
            it.copy(
                isUnlocked = true,
                errorMessage = null,
                statusMessage = null
            )
        }
    }

    fun onBiometricError(message: String) {
        _uiState.update {
            it.copy(
                errorMessage = message,
                statusMessage = null
            )
        }
    }

    fun fallbackToPasswordLogin(
        reason: String = "No device screen lock configured. Please sign in with your password."
    ) {
        authRepository.signOut()
        _uiState.update {
            AuthUiState(
                isLoading = false,
                isAuthenticated = false,
                isUnlocked = false,
                userEmail = null,
                errorMessage = null,
                statusMessage = reason
            )
        }
    }

    fun signOut() {
        authRepository.signOut()
        _uiState.value = AuthUiState()
    }

    fun clearMessages() {
        _uiState.update {
            it.copy(
                errorMessage = null,
                statusMessage = null
            )
        }
    }

    companion object {
        fun provideFactory(
            authRepository: AuthRepository = AuthRepository()
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
                    return AuthViewModel(authRepository) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
