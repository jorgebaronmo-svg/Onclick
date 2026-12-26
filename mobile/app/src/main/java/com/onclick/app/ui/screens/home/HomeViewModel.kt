package com.onclick.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onclick.app.core.network.ApiResult
import com.onclick.app.core.storage.SessionManager
import com.onclick.app.data.model.CanchaDto
import com.onclick.app.data.model.CentroDeportivoDto
import com.onclick.app.data.model.UserDto
import com.onclick.app.data.repository.CatalogRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val user: UserDto? = null,
    val selectedCiudad: String? = null,
    val selectedSedeId: Int? = null,
    val centros: List<CentroDeportivoDto> = emptyList(),
    val canchas: List<CanchaDto> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val isNetworkError: Boolean = false
) {
    val ciudadesDisponibles: List<String>
        get() = centros.mapNotNull { it.ciudad?.takeIf { c -> c.isNotBlank() } }
            .distinct()
            .sorted()

    val canchasVisibles: List<CanchaDto>
        get() = canchas.filter { cancha ->
            val matchesSede = selectedSedeId == null || cancha.centroDeportivoId == selectedSedeId
            val matchesCity = selectedCiudad == null || cancha.ciudad.equals(selectedCiudad, ignoreCase = true)
            matchesSede && matchesCity
        }

    val centrosVisibles: List<CentroDeportivoDto>
        get() = if (selectedCiudad == null) {
            centros
        } else {
            centros.filter { it.ciudad.equals(selectedCiudad, ignoreCase = true) }
        }
}

class HomeViewModel(
    private val catalogRepository: CatalogRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            sessionManager.sessionFlow.collect { session ->
                _uiState.update { it.copy(user = session?.user) }
            }
        }
        loadCatalog(isRefresh = false)
    }

    fun selectCiudad(ciudad: String?) {
        _uiState.update { state ->
            val newCiudad = if (state.selectedCiudad == ciudad) null else ciudad
            state.copy(selectedCiudad = newCiudad, selectedSedeId = null)
        }
    }

    fun selectSede(sedeId: Int?) {
        _uiState.update { state ->
            state.copy(selectedSedeId = if (state.selectedSedeId == sedeId) null else sedeId)
        }
    }

    fun loadCatalog(isRefresh: Boolean = true) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !isRefresh && it.centros.isEmpty() && it.canchas.isEmpty(),
                    isRefreshing = isRefresh,
                    errorMessage = null,
                    isNetworkError = false
                )
            }

            val centrosDeferred = async { catalogRepository.getCentrosDeportivos() }
            val canchasDeferred = async { catalogRepository.getCanchas() }

            val centrosRes = centrosDeferred.await()
            val canchasRes = canchasDeferred.await()

            when {
                centrosRes is ApiResult.Success && canchasRes is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            centros = centrosRes.data.data,
                            canchas = canchasRes.data.data,
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = null
                        )
                    }
                }
                centrosRes is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = centrosRes.error.message,
                            isNetworkError = centrosRes.error.isNetworkOrTimeout
                        )
                    }
                }
                canchasRes is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            errorMessage = canchasRes.error.message,
                            isNetworkError = canchasRes.error.isNetworkOrTimeout
                        )
                    }
                }
            }
        }
    }
}
