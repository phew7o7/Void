package com.example.feature.auth

import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.util.AuthRepositoryProvider
import com.example.data.repository.AuthRepository
import com.example.domain.model.AuthState
import com.example.domain.model.ProfileValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    val authState: StateFlow<AuthState> = authRepository.authState

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true, errorMessage = null)
            try {
                val result = authRepository.signInWithGoogle(context)
                result.onFailure { exception ->
                    _uiState.value = AuthUiState(
                        isLoading = false,
                        errorMessage = getUserFriendlyErrorMessage(exception)
                    )
                }.onSuccess {
                    _uiState.value = AuthUiState(isLoading = false, errorMessage = null)
                }
            } catch (e: Exception) {
                _uiState.value = AuthUiState(
                    isLoading = false,
                    errorMessage = getUserFriendlyErrorMessage(e)
                )
            } finally {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun signInAsGuest() {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true, errorMessage = null)
            try {
                val result = authRepository.signInAnonymously()
                result.onFailure { exception ->
                    _uiState.value = AuthUiState(
                        isLoading = false,
                        errorMessage = exception.message ?: "Failed to sign in as guest."
                    )
                }.onSuccess {
                    _uiState.value = AuthUiState(isLoading = false, errorMessage = null)
                }
            } catch (e: Exception) {
                _uiState.value = AuthUiState(
                    isLoading = false,
                    errorMessage = e.message ?: "An unexpected error occurred."
                )
            } finally {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun createProfile(displayName: String) {
        val validation = ProfileValidator.validateDisplayName(displayName)
        if (validation.isFailure) {
            _uiState.value = _uiState.value.copy(
                errorMessage = validation.exceptionOrNull()?.message ?: "Please enter a valid display name."
            )
            return
        }

        val validatedName = validation.getOrThrow()

        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true, errorMessage = null)
            try {
                val result = authRepository.createProfile(validatedName)
                result.onFailure { exception ->
                    _uiState.value = AuthUiState(
                        isLoading = false,
                        errorMessage = getUserFriendlyErrorMessage(exception)
                    )
                }.onSuccess {
                    _uiState.value = AuthUiState(isLoading = false, errorMessage = null)
                }
            } catch (e: Exception) {
                _uiState.value = AuthUiState(
                    isLoading = false,
                    errorMessage = getUserFriendlyErrorMessage(e)
                )
            } finally {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true, errorMessage = null)
            try {
                authRepository.signOut()
            } catch (e: Exception) {
                _uiState.value = AuthUiState(isLoading = false, errorMessage = getUserFriendlyErrorMessage(e))
            } finally {
                _uiState.value = AuthUiState(isLoading = false, errorMessage = null)
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    private fun getUserFriendlyErrorMessage(exception: Throwable): String {
        val message = exception.message ?: ""
        return when {
            exception is NoCredentialException || message.contains("No credentials", ignoreCase = true) ->
                "No Google account found on device. Please add a Google account in device Settings to sign in."
            exception is GetCredentialCancellationException || message.contains("cancel", ignoreCase = true) ->
                "Sign-in was cancelled."
            message.contains("firebase", ignoreCase = true) ->
                "Firebase authentication failed. Please check your network and try again."
            message.contains("network", ignoreCase = true) ->
                "Network error. Please check your connection."
            else ->
                "Google sign-in failed. Please try again."
        }
    }
}

class AuthViewModelFactory(
    private val authRepository: AuthRepository = AuthRepositoryProvider.instance
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
            return AuthViewModel(authRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
