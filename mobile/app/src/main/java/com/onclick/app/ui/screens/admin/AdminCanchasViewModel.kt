package com.onclick.app.ui.screens.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onclick.app.core.network.ApiResult
import com.onclick.app.data.model.CanchaDto
import com.onclick.app.data.model.CanchaRequest
import com.onclick.app.data.model.CentroDeportivoDto
import com.onclick.app.data.repository.AdminRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminCanchasUiState(
    val canchas: List<CanchaDto> = emptyList(),
    val sedes: List<CentroDeportivoDto> = emptyList(),
    val selectedSedeFilterId: Int? = null,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val feedbackMessage: String? = null,
    val isFeedbackError: Boolean = false,
    val isFeedbackWarning: Boolean = false,
    val editingCancha: CanchaDto? = null,
    val showFormDialog: Boolean = false,
    val formError: String? = null,
    val deleteTarget: CanchaDto? = null
)

class AdminCanchasViewModel(
    private val adminRepository: AdminRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminCanchasUiState())
    val uiState: StateFlow<AdminCanchasUiState> = _uiState.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll(filterSedeId: Int? = _uiState.value.selectedSedeFilterId) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, selectedSedeFilterId = filterSedeId) }
            val sedesRes = adminRepository.getCentrosAdmin()
            val canchasRes = adminRepository.getCanchasAdmin(centroDeportivoId = filterSedeId)

            val sedes = if (sedesRes is ApiResult.Success) sedesRes.data.data else _uiState.value.sedes
            when (canchasRes) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            canchas = canchasRes.data.data,
                            sedes = sedes,
                            isLoading = false
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            sedes = sedes,
                            isLoading = false,
                            feedbackMessage = canchasRes.error.message,
                            isFeedbackError = true,
                            isFeedbackWarning = false
                        )
                    }
                }
            }
        }
    }

    fun openCreateDialog() {
        _uiState.update { it.copy(editingCancha = null, showFormDialog = true, formError = null) }
    }

    fun openEditDialog(cancha: CanchaDto) {
        _uiState.update { it.copy(editingCancha = cancha, showFormDialog = true, formError = null) }
    }

    fun dismissFormDialog() {
        _uiState.update { it.copy(showFormDialog = false, editingCancha = null, formError = null) }
    }

    fun requestDelete(cancha: CanchaDto) {
        _uiState.update { it.copy(deleteTarget = cancha) }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(deleteTarget = null) }
    }

    fun saveCancha(request: CanchaRequest) {
        val editing = _uiState.value.editingCancha
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, formError = null) }
            val result = if (editing == null) {
                adminRepository.createCancha(request)
            } else {
                adminRepository.updateCancha(editing.id, request)
            }
            when (result) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            showFormDialog = false,
                            editingCancha = null,
                            feedbackMessage = result.data.message ?: "Cancha guardada correctamente.",
                            isFeedbackError = false,
                            isFeedbackWarning = false
                        )
                    }
                    loadAll()
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(isSaving = false, formError = result.error.message)
                    }
                }
            }
        }
    }

    fun toggleEstado(cancha: CanchaDto) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            when (val result = adminRepository.toggleCanchaEstado(cancha.id)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            feedbackMessage = result.data.message ?: "Estado actualizado.",
                            isFeedbackError = false,
                            isFeedbackWarning = false
                        )
                    }
                    loadAll()
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            feedbackMessage = result.error.message,
                            isFeedbackError = true,
                            isFeedbackWarning = false
                        )
                    }
                }
            }
        }
    }

    fun confirmDelete() {
        val target = _uiState.value.deleteTarget ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, deleteTarget = null) }
            when (val result = adminRepository.deleteCancha(target.id)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            feedbackMessage = result.data.message,
                            isFeedbackError = false,
                            isFeedbackWarning = result.data.action == "deactivated"
                        )
                    }
                    loadAll()
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            feedbackMessage = result.error.message,
                            isFeedbackError = true,
                            isFeedbackWarning = false
                        )
                    }
                }
            }
        }
    }
}
