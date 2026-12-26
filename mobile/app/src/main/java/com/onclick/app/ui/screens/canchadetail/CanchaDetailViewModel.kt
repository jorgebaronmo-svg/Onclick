package com.onclick.app.ui.screens.canchadetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onclick.app.core.network.ApiResult
import com.onclick.app.core.util.Formatters
import com.onclick.app.data.model.AvailableSlotDto
import com.onclick.app.data.model.BloqueHorarioDto
import com.onclick.app.data.model.CreateReservaRequest
import com.onclick.app.data.model.PaymentMethods
import com.onclick.app.data.model.ReservaDto
import com.onclick.app.data.repository.CatalogRepository
import com.onclick.app.data.repository.ReservasRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CanchaDetailUiState(
    val canchaId: Int,
    val canchaNombre: String,
    val sede: String,
    val precioHora: Int,
    val selectedFecha: String = Formatters.todayIsoDate(),
    val selectedDuracion: Int = 1,
    val bloques: List<BloqueHorarioDto> = emptyList(),
    val availableSlots: List<AvailableSlotDto> = emptyList(),
    val selectedHoraInicio: String? = null,
    val selectedMetodoPago: String = PaymentMethods.EFECTIVO,
    val referenciaPago: String = "",
    val isLoadingSlots: Boolean = true,
    val isSubmitting: Boolean = false,
    val slotsError: String? = null,
    val submitError: String? = null,
    val conflictSuggestions: List<AvailableSlotDto> = emptyList(),
    val createdReserva: ReservaDto? = null,
    val createdMessage: String? = null
) {
    val totalEstimado: Int get() = precioHora * selectedDuracion
    val isDigitalPayment: Boolean get() = selectedMetodoPago in PaymentMethods.digital
}

class CanchaDetailViewModel(
    private val catalogRepository: CatalogRepository,
    private val reservasRepository: ReservasRepository,
    canchaId: Int,
    canchaNombre: String,
    sede: String,
    precioHora: Int
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CanchaDetailUiState(
            canchaId = canchaId,
            canchaNombre = canchaNombre,
            sede = sede,
            precioHora = precioHora
        )
    )
    val uiState: StateFlow<CanchaDetailUiState> = _uiState.asStateFlow()

    init {
        loadDisponibilidad()
    }

    fun onFechaSelected(isoDate: String) {
        _uiState.update {
            it.copy(
                selectedFecha = isoDate,
                selectedHoraInicio = null,
                submitError = null,
                conflictSuggestions = emptyList()
            )
        }
        loadDisponibilidad()
    }

    fun onDuracionSelected(hours: Int) {
        _uiState.update {
            it.copy(
                selectedDuracion = hours,
                selectedHoraInicio = null,
                submitError = null,
                conflictSuggestions = emptyList()
            )
        }
        loadDisponibilidad()
    }

    fun onSlotSelected(horaInicio: String) {
        _uiState.update {
            it.copy(
                selectedHoraInicio = horaInicio,
                submitError = null,
                conflictSuggestions = emptyList()
            )
        }
    }

    fun onMetodoPagoSelected(metodo: String) {
        _uiState.update {
            it.copy(
                selectedMetodoPago = metodo,
                referenciaPago = if (metodo in PaymentMethods.digital) it.referenciaPago else ""
            )
        }
    }

    fun onReferenciaChange(value: String) {
        _uiState.update { it.copy(referenciaPago = value.take(100)) }
    }

    fun loadDisponibilidad() {
        val current = _uiState.value
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoadingSlots = true, slotsError = null, selectedHoraInicio = null)
            }
            when (val result = catalogRepository.getDisponibilidad(
                canchaId = current.canchaId,
                fecha = current.selectedFecha,
                duracion = current.selectedDuracion
            )) {
                is ApiResult.Success -> {
                    val d = result.data
                    _uiState.update {
                        it.copy(
                            canchaNombre = d.canchaNombre,
                            sede = d.sede ?: it.sede,
                            precioHora = d.precioHora,
                            bloques = d.bloques,
                            availableSlots = d.availableSlots,
                            isLoadingSlots = false,
                            slotsError = null
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isLoadingSlots = false, slotsError = result.error.message)
                    }
                }
            }
        }
    }

    fun submitReserva() {
        val current = _uiState.value
        val hora = current.selectedHoraInicio
        if (hora == null) {
            _uiState.update { it.copy(submitError = "Selecciona primero un horario disponible.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, submitError = null, conflictSuggestions = emptyList()) }
            val request = CreateReservaRequest(
                canchaId = current.canchaId,
                fecha = current.selectedFecha,
                horaInicio = hora,
                duracion = current.selectedDuracion,
                metodoPago = current.selectedMetodoPago,
                referenciaPago = current.referenciaPago.trim().takeIf { current.isDigitalPayment && it.isNotEmpty() }
            )
            when (val result = reservasRepository.createReserva(request)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            createdReserva = result.data.data,
                            createdMessage = result.data.message ?: "Reserva confirmada correctamente."
                        )
                    }
                }
                is ApiResult.Error -> {
                    val err = result.error
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            submitError = err.message,
                            conflictSuggestions = err.availableSlots
                        )
                    }
                    if (err.code == 409) {
                        loadDisponibilidad()
                    }
                }
            }
        }
    }

    fun dismissSuccessDialog() {
        _uiState.update { it.copy(createdReserva = null, createdMessage = null) }
    }
}
