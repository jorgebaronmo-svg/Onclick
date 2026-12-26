package com.onclick.app.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onclick.app.core.network.ApiResult
import com.onclick.app.core.storage.SessionManager
import com.onclick.app.data.model.UserDto
import com.onclick.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HealthCheckResult(
    val isSuccess: Boolean,
    val httpCode: Int?,
    val latencyMs: Long,
    val statusText: String
)

data class ProfileUiState(
    val user: UserDto? = null,
    val isLoggingOut: Boolean = false,
    val showLogoutDialog: Boolean = false,
    val isCheckingHealth: Boolean = false,
    val healthResult: HealthCheckResult? = null
)

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _loggedOut = MutableStateFlow(false)
    val loggedOut: StateFlow<Boolean> = _loggedOut.asStateFlow()

    init {
        viewModelScope.launch {
            sessionManager.sessionFlow.collect { session ->
                _uiState.update { it.copy(user = session?.user) }
            }
        }
    }

    fun openLogoutDialog() = _uiState.update { it.copy(showLogoutDialog = true) }
    fun dismissLogoutDialog() = _uiState.update { it.copy(showLogoutDialog = false) }

    fun confirmLogout() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingOut = true, showLogoutDialog = false) }
            authRepository.logout()
            _uiState.update { it.copy(isLoggingOut = false) }
            _loggedOut.value = true
        }
    }

    fun checkApiHealth() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingHealth = true, healthResult = null) }
            when (val result = authRepository.checkHealth()) {
                is ApiResult.Success -> {
                    val body = result.data
                    _uiState.update {
                        it.copy(
                            isCheckingHealth = false,
                            healthResult = HealthCheckResult(
                                isSuccess = true,
                                httpCode = result.httpCode,
                                latencyMs = result.latencyMs,
                                statusText = "${body.app ?: "Onclick API"} · ${body.status} (v${body.version ?: "1.0"})"
                            )
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isCheckingHealth = false,
                            healthResult = HealthCheckResult(
                                isSuccess = false,
                                httpCode = result.error.code,
                                latencyMs = result.error.latencyMs,
                                statusText = result.error.message
                            )
                        )
                    }
                }
            }
        }
    }
}
