package com.investmate.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.investmate.app.data.local.entity.UserEntity
import com.investmate.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Checking)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    init {
        checkExistingSession()
    }

    private fun checkExistingSession() {
        viewModelScope.launch {
            try {
                val existing = authRepository.getExistingUserOnce()
                if (existing != null) {
                    _authState.value = AuthState.Authenticated(existing)
                } else {
                    _authState.value = AuthState.NeedsOnboarding
                }
            } catch (_: Exception) {
                _authState.value = AuthState.NeedsOnboarding
            }
        }
    }

    fun completeOnboarding(displayName: String, email: String, loadSampleData: Boolean) {
        val trimmedName = displayName.trim()
        if (trimmedName.length < 2) {
            _authState.value = AuthState.Error("Please enter your name (at least 2 characters).")
            return
        }
        val trimmedEmail = email.trim()
        if (trimmedEmail.isNotEmpty() && !trimmedEmail.contains("@")) {
            _authState.value = AuthState.Error("Enter a valid email address or leave it blank.")
            return
        }

        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                val user = authRepository.completeOnboarding(
                    displayName = trimmedName,
                    email = trimmedEmail,
                    loadSampleData = loadSampleData
                )
                _authState.value = AuthState.Authenticated(user)
            } catch (e: Exception) {
                _authState.value = AuthState.Error(e.localizedMessage ?: "Could not initialize vault.")
            }
        }
    }

    fun attemptSignIn() {
        completeOnboarding(displayName = "Investor", email = "", loadSampleData = true)
    }

    sealed interface AuthState {
        object Checking : AuthState
        object NeedsOnboarding : AuthState
        object Loading : AuthState
        data class Authenticated(val user: UserEntity) : AuthState
        data class Error(val msg: String) : AuthState
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return AuthViewModel(authRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}