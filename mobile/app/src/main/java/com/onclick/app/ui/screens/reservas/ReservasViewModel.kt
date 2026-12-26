package com.onclick.app.ui.screens.reservas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onclick.app.core.network.ApiResult
import com.onclick.app.data.model.ReservaDto
import com.onclick.app.data.repository.ReservasRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReservasUiState(
    val reservas: List<ReservaDto> = emptyList(),
    val selectedEstado: String? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val isNetworkError: Boolean = false,
    val feedbackMessage: String? = null,
    val cancelTarget: ReservaDto? = null,
    val cancelLoading: Boolean = false,
    val cancelError: String? = null
)

class ReservasViewModel(
    private val reservasRepository: ReservasRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReservasUiState())
    val uiState: StateFlow<ReservasUiState> = _uiState.asStateFlow()

    init {
        loadReservas(isRefresh = false)
    }

    fun selectEstado(estado: String?) {
        val next = if (_uiState.value.selectedEstado == estado) null else estado
        _uiState.update { it.copy(selectedEstado = next) }
        loadReservas(isRefresh = true)
    }

    fun loadReservas(isRefresh: Boolean = true) {
        val estadoFilter = _uiState.value.selectedEstado
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !isRefresh && it.reservas.isEmpty(),
                    isRefreshing = isRefresh,
                    errorMessage = null,
                    isNetworkError = false
                )
            }
            when (val result = reservasRepository.getReservas(estado = estadoFilter)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            reservas = result.data.data,
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = result.error.message,
                            isNetworkError = result.error.isNetworkOrTimeout
                        )
                    }
                }
            }
        }
    }

    fun openCancelDialog(reserva: ReservaDto) {
        _uiState.update { it.copy(cancelTarget = reserva, cancelError = null, feedbackMessage = null) }
    }

    fun dismissCancelDialog() {
        _uiState.update { it.copy(cancelTarget = null, cancelError = null, cancelLoading = false) }
    }

    fun confirmCancel(motivo: String) {
        val target = _uiState.value.cancelTarget ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(cancelLoading = true, cancelError = null) }
            when (val result = reservasRepository.cancelReserva(target.id, motivo)) {
                is ApiResult.Success -> {
                    val updated = result.data.data
                    _uiState.update { state ->
                        val nextList = state.reservas.map { if (it.id == updated.id) updated else it }
                        state.copy(
                            reservas = nextList,
                            cancelTarget = null,
                            cancelLoading = false,
                            feedbackMessage = result.data.message ?: "Reserva cancelada correctamente."
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(cancelLoading = false, cancelError = result.error.message)
                    }
                }
            }
        }
    }
}
