package com.onclick.app.ui.screens.login

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onclick.app.core.network.ApiResult
import com.onclick.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val isLoading: Boolean = false,
    val bannerMessage: String? = null,
    val bannerIsError: Boolean = false,
    val showForgotDialog: Boolean = false,
    val forgotStep: ForgotStep = ForgotStep.REQUEST_CODE,
    val forgotEmail: String = "",
    val forgotCode: String = "",
    val forgotNewPassword: String = "",
    val forgotConfirmPassword: String = "",
    val forgotLoading: Boolean = false,
    val forgotMessage: String? = null,
    val forgotError: String? = null
)

enum class ForgotStep { REQUEST_CODE, RESET_PASSWORD }

data class PendingOtpNavigation(
    val email: String,
    val mailSent: Boolean,
    val expiresInMinutes: Int,
    val message: String
)

class LoginViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _navigateToOtp = MutableStateFlow<PendingOtpNavigation?>(null)
    val navigateToOtp: StateFlow<PendingOtpNavigation?> = _navigateToOtp.asStateFlow()

    fun applyPrefilledEmail(email: String?, infoMessage: String?) {
        _uiState.update { state ->
            state.copy(
                email = if (!email.isNullOrBlank()) email else state.email,
                bannerMessage = infoMessage ?: state.bannerMessage,
                bannerIsError = false
            )
        }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, bannerMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, bannerMessage = null) }
    }

    fun submitLogin() {
        val current = _uiState.value
        val emailTrimmed = current.email.trim()
        var valid = true
        var emailErr: String? = null
        var passErr: String? = null

        if (emailTrimmed.isEmpty()) {
            emailErr = "Ingresa tu correo electrónico."
            valid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(emailTrimmed).matches()) {
            emailErr = "Ingresa un correo electrónico válido."
            valid = false
        }

        if (current.password.isEmpty()) {
            passErr = "Ingresa tu contraseña."
            valid = false
        }

        if (!valid) {
            _uiState.update { it.copy(emailError = emailErr, passwordError = passErr) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, bannerMessage = null, emailError = null, passwordError = null) }
            when (val result = authRepository.login(emailTrimmed, current.password)) {
                is ApiResult.Success -> {
                    val data = result.data
                    _uiState.update { it.copy(isLoading = false) }
                    _navigateToOtp.value = PendingOtpNavigation(
                        email = data.email,
                        mailSent = data.mailSent,
                        expiresInMinutes = data.expiresInMinutes,
                        message = data.message
                    )
                }
                is ApiResult.Error -> {
                    val err = result.error
                    val msg = if (err.isNetworkOrTimeout) {
                        "No pudimos conectar con el servidor. El servidor puede tardar hasta 45 s en despertar; revisa tu conexión e inténtalo de nuevo."
                    } else {
                        err.message
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            emailError = err.firstFieldError("email"),
                            passwordError = err.firstFieldError("password"),
                            bannerMessage = msg,
                            bannerIsError = true
                        )
                    }
                }
            }
        }
    }

    fun consumeOtpNavigation() {
        _navigateToOtp.value = null
    }

    fun openForgotPassword() {
        _uiState.update {
            it.copy(
                showForgotDialog = true,
                forgotStep = ForgotStep.REQUEST_CODE,
                forgotEmail = it.email.trim(),
                forgotCode = "",
                forgotNewPassword = "",
                forgotConfirmPassword = "",
                forgotMessage = null,
                forgotError = null
            )
        }
    }

    fun dismissForgotPassword() {
        _uiState.update { it.copy(showForgotDialog = false, forgotLoading = false) }
    }

    fun onForgotEmailChange(v: String) = _uiState.update { it.copy(forgotEmail = v, forgotError = null) }
    fun onForgotCodeChange(v: String) = _uiState.update {
        it.copy(forgotCode = v.filter(Char::isDigit).take(6), forgotError = null)
    }
    fun onForgotNewPasswordChange(v: String) = _uiState.update { it.copy(forgotNewPassword = v, forgotError = null) }
    fun onForgotConfirmPasswordChange(v: String) = _uiState.update { it.copy(forgotConfirmPassword = v, forgotError = null) }

    fun sendForgotCode() {
        val email = _uiState.value.forgotEmail.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.update { it.copy(forgotError = "Ingresa un correo electrónico válido.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(forgotLoading = true, forgotError = null, forgotMessage = null) }
            when (val result = authRepository.forgotPassword(email)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            forgotLoading = false,
                            forgotStep = ForgotStep.RESET_PASSWORD,
                            forgotMessage = result.data.message
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(forgotLoading = false, forgotError = result.error.message) }
                }
            }
        }
    }

    fun submitPasswordReset() {
        val s = _uiState.value
        if (s.forgotCode.length != 6) {
            _uiState.update { it.copy(forgotError = "El código debe tener exactamente 6 dígitos.") }
            return
        }
        if (s.forgotNewPassword.length < 8) {
            _uiState.update { it.copy(forgotError = "La contraseña debe tener al menos 8 caracteres, mayúscula, minúscula y número.") }
            return
        }
        if (s.forgotNewPassword != s.forgotConfirmPassword) {
            _uiState.update { it.copy(forgotError = "Las contraseñas no coinciden.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(forgotLoading = true, forgotError = null) }
            when (val result = authRepository.resetPasswordCode(
                email = s.forgotEmail.trim(),
                code = s.forgotCode,
                password = s.forgotNewPassword,
                passwordConfirmation = s.forgotConfirmPassword
            )) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            forgotLoading = false,
                            showForgotDialog = false,
                            email = s.forgotEmail.trim(),
                            password = "",
                            bannerMessage = result.data.message,
                            bannerIsError = false
                        )
                    }
                }
                is ApiResult.Error -> {
                    _uiState.update { it.copy(forgotLoading = false, forgotError = result.error.message) }
                }
            }
        }
    }
}
