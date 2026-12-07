package com.saush.pulse.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.saush.pulse.data.remote.Listener
import com.saush.pulse.data.repository.HomeRepository
import java.io.IOException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class HomeUiState(
    val loading: Boolean = true,
    val topUpLoading: Boolean = false,
    val balancePaise: Int = 0,
    val listeners: List<Listener> = emptyList(),
    val selectedTopUpPaise: Int = 500,
    val error: String? = null,
    val message: String? = null,
)

class HomeViewModel(private val repository: HomeRepository) : ViewModel() {
    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init { refresh() }

    fun refresh() {
        if (state.value.loading && state.value.listeners.isNotEmpty()) return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            runCatching {
                val wallet = async { repository.loadWallet() }
                val listeners = async { repository.loadListeners() }
                wallet.await() to listeners.await()
            }.onSuccess { (wallet, listeners) ->
                _state.update {
                    it.copy(
                        loading = false,
                        balancePaise = wallet.balancePaise,
                        listeners = listeners.listeners,
                    )
                }
            }.onFailure { error ->
                _state.update { it.copy(loading = false, error = error.friendlyMessage()) }
            }
        }
    }

    fun selectTopUp(amountPaise: Int) {
        _state.update { it.copy(selectedTopUpPaise = amountPaise, message = null, error = null) }
    }

    fun topUp() {
        if (state.value.topUpLoading) return
        val amount = state.value.selectedTopUpPaise
        _state.update { it.copy(topUpLoading = true, error = null, message = null) }
        viewModelScope.launch {
            runCatching { repository.topUp(amount) }
                .onSuccess { wallet ->
                    _state.update {
                        it.copy(
                            topUpLoading = false,
                            balancePaise = wallet.balancePaise,
                            message = "₹${amount / 100} added to your wallet",
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(topUpLoading = false, error = error.friendlyMessage())
                    }
                }
        }
    }

    private fun Throwable.friendlyMessage() = when (this) {
        is IOException -> "Cannot reach the server. Check the backend connection."
        is HttpException -> when (code()) {
            401 -> "Your session expired. Please sign in again."
            else -> "The server could not complete the request."
        }
        else -> message ?: "Something went wrong. Please try again."
    }

    class Factory(private val repository: HomeRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HomeViewModel(repository) as T
    }
}
