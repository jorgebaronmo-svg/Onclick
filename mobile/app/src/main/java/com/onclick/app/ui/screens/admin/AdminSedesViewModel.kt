package com.onclick.app.ui.screens.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onclick.app.core.network.ApiResult
import com.onclick.app.data.model.CentroDeportivoDto
import com.onclick.app.data.model.CentroRequest
import com.onclick.app.data.model.MunicipioDto
import com.onclick.app.data.repository.AdminRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminSedesUiState(
    val sedes: List<CentroDeportivoDto> = emptyList(),
    val municipios: List<MunicipioDto> = emptyList(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val feedbackMessage: String? = null,
    val isFeedbackError: Boolean = false,
    val isFeedbackWarning: Boolean = false,
    val editingCentro: CentroDeportivoDto? = null,
    val showFormDialog: Boolean = false,
    val formError: String? = null,
    val deleteTarget: CentroDeportivoDto? = null
)

class AdminSedesViewModel(
    private val adminRepository: AdminRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminSedesUiState())
    val uiState: StateFlow<AdminSedesUiState> = _uiState.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val municipiosRes = adminRepository.getMunicipios()
            val centrosRes = adminRepository.getCentrosAdmin()

            val municipios = if (municipiosRes is ApiResult.Success) municipiosRes.data.data else emptyList()
            when (centrosRes) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            sedes = centrosRes.data.data,
                            municipios = if (municipios.isNotEmpty()) municipios else it.municipios,
                            isLoading = false
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            municipios = if (municipios.isNotEmpty()) municipios else it.municipios,
                            isLoading = false,
                            feedbackMessage = centrosRes.error.message,
                            isFeedbackError = true,
                            isFeedbackWarning = false
                        )
                    }
                }
            }
        }
    }

    fun openCreateDialog() {
        _uiState.update { it.copy(editingCentro = null, showFormDialog = true, formError = null) }
    }

    fun openEditDialog(centro: CentroDeportivoDto) {
        _uiState.update { it.copy(editingCentro = centro, showFormDialog = true, formError = null) }
    }

    fun dismissFormDialog() {
        _uiState.update { it.copy(showFormDialog = false, editingCentro = null, formError = null) }
    }

    fun requestDelete(centro: CentroDeportivoDto) {
        _uiState.update { it.copy(deleteTarget = centro) }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(deleteTarget = null) }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null, isFeedbackError = false, isFeedbackWarning = false) }
    }

    fun saveCentro(request: CentroRequest) {
        val editing = _uiState.value.editingCentro
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, formError = null) }
            val result = if (editing == null) {
                adminRepository.createCentro(request)
            } else {
                adminRepository.updateCentro(editing.id, request)
            }
            when (result) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            showFormDialog = false,
                            editingCentro = null,
                            feedbackMessage = result.data.message ?: "Sede guardada correctamente.",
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

    fun toggleEstado(centro: CentroDeportivoDto) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            when (val result = adminRepository.toggleCentroEstado(centro.id)) {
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
            when (val result = adminRepository.deleteCentro(target.id)) {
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
