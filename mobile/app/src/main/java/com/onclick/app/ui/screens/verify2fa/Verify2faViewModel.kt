package com.onclick.app.ui.screens.verify2fa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onclick.app.core.network.ApiResult
import com.onclick.app.data.repository.AuthRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Verify2faUiState(
    val email: String,
    val mailSent: Boolean,
    val code: String = "",
    val secondsRemaining: Int,
    val resendCooldownSeconds: Int = 60,
    val isLoading: Boolean = false,
    val isResending: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
) {
    val isExpired: Boolean get() = secondsRemaining <= 0
    val canResend: Boolean get() = resendCooldownSeconds <= 0 && !isResending && !isLoading
}

class Verify2faViewModel(
    private val authRepository: AuthRepository,
    email: String,
    mailSent: Boolean,
    expiresInMinutes: Int,
    initialMessage: String?
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        Verify2faUiState(
            email = email,
            mailSent = mailSent,
            secondsRemaining = (expiresInMinutes.coerceAtLeast(1)) * 60,
            resendCooldownSeconds = if (mailSent) 60 else 0,
            infoMessage = initialMessage
        )
    )
    val uiState: StateFlow<Verify2faUiState> = _uiState.asStateFlow()

    private val _authenticated = MutableStateFlow(false)
    val authenticated: StateFlow<Boolean> = _authenticated.asStateFlow()

    private var timerJob: Job? = null

    init {
        startTimers()
    }

    private fun startTimers() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_uiState.value.secondsRemaining > 0 || _uiState.value.resendCooldownSeconds > 0) {
                delay(1000L)
                _uiState.update {
                    it.copy(
                        secondsRemaining = (it.secondsRemaining - 1).coerceAtLeast(0),
                        resendCooldownSeconds = (it.resendCooldownSeconds - 1).coerceAtLeast(0)
                    )
                }
            }
        }
    }

    fun onCodeChange(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(code = digitsOnly, errorMessage = null) }
    }

    fun resendCode() {
        val s = _uiState.value
        if (!s.canResend) return

        viewModelScope.launch {
            _uiState.update { it.copy(isResending = true, errorMessage = null) }
            when (val result = authRepository.resend2fa(s.email)) {
                is ApiResult.Success -> {
                    val data = result.data
                    _uiState.update {
                        it.copy(
                            isResending = false,
                            mailSent = data.mailSent,
                            secondsRemaining = if (data.mailSent) {
                                (data.expiresInMinutes.coerceAtLeast(1)) * 60
                            } else {
                                it.secondsRemaining
                            },
                            resendCooldownSeconds = if (data.mailSent) 60 else 15,
                            infoMessage = data.message,
                            errorMessage = null
                        )
                    }
                    startTimers()
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isResending = false,
                            errorMessage = result.error.message
                        )
                    }
                }
            }
        }
    }

    fun submitCode() {
        val s = _uiState.value
        if (s.isExpired) {
            _uiState.update {
                it.copy(errorMessage = "El código expiró. Usa 'Reenviar código' o vuelve a iniciar sesión.")
            }
            return
        }
        if (s.code.length != 6) {
            _uiState.update { it.copy(errorMessage = "Ingresa los 6 dígitos del código enviado a tu correo.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = authRepository.verify2fa(s.email, s.code)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    _authenticated.value = true
                }
                is ApiResult.Error -> {
                    val msg = if (result.error.isNetworkOrTimeout) {
                        "No pudimos validar el código por un problema de conexión. El servidor puede tardar hasta 45 s en despertar."
                    } else {
                        result.error.message
                    }
                    _uiState.update { it.copy(isLoading = false, errorMessage = msg) }
                }
            }
        }
    }
}
