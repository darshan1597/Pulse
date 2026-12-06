package com.saush.pulse.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.saush.pulse.data.repository.AuthRepository
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class AuthUiState(
    val initializing: Boolean = true,
    val phoneDigits: String = "0000000001",
    val otp: String = "",
    val developmentOtp: String? = null,
    val otpRequested: Boolean = false,
    val authenticated: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
)

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val authenticated = repository.restoreSession()
            _state.update { it.copy(initializing = false, authenticated = authenticated) }
        }
    }

    fun updatePhone(value: String) {
        _state.update {
            it.copy(phoneDigits = value.filter(Char::isDigit).take(10), error = null)
        }
    }

    fun updateOtp(value: String) {
        _state.update { it.copy(otp = value.filter(Char::isDigit).take(6), error = null) }
    }

    fun requestOtp() {
        val digits = state.value.phoneDigits
        if (digits.length != 10) {
            _state.update { it.copy(error = "Enter a valid 10-digit phone number") }
            return
        }

        launchRequest {
            val response = repository.requestOtp("+91$digits")
            _state.update {
                it.copy(
                    loading = false,
                    otpRequested = true,
                    developmentOtp = response.devCode,
                )
            }
        }
    }

    fun verifyOtp() {
        val current = state.value
        if (current.otp.length != 6) {
            _state.update { it.copy(error = "Enter the six-digit OTP") }
            return
        }

        launchRequest {
            repository.verifyOtp("+91${current.phoneDigits}", current.otp)
            _state.update { it.copy(loading = false, authenticated = true) }
        }
    }

    fun returnToPhone() {
        _state.update {
            it.copy(otp = "", developmentOtp = null, otpRequested = false, error = null)
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _state.value = AuthUiState(initializing = false)
        }
    }

    private fun launchRequest(block: suspend () -> Unit) {
        if (state.value.loading) return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            runCatching { block() }
                .onFailure { error ->
                    _state.update {
                        it.copy(loading = false, error = error.toFriendlyMessage())
                    }
                }
        }
    }

    private fun Throwable.toFriendlyMessage() = when (this) {
        is IOException -> "Cannot reach the server. Check that the backend is running."
        is HttpException -> when (code()) {
            400 -> "Check the entered details and try again."
            401 -> "The OTP is incorrect or expired."
            404 -> "The seeded caller account was not found."
            else -> "The server could not complete the request."
        }
        else -> message ?: "Something went wrong. Please try again."
    }

    class Factory(private val repository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(repository) as T
        }
    }
}

