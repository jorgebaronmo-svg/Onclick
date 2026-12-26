package com.onclick.app.ui.screens.register

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onclick.app.core.network.ApiResult
import com.onclick.app.data.model.MunicipioCatalog
import com.onclick.app.data.model.MunicipioOption
import com.onclick.app.data.model.RegisterRequest
import com.onclick.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val name: String = "",
    val senombre: String = "",
    val apellido: String = "",
    val seapellido: String = "",
    val telefono: String = "",
    val direccion: String = "",
    val selectedMunicipio: MunicipioOption = MunicipioCatalog.items.first(),
    val email: String = "",
    val password: String = "",
    val passwordConfirmation: String = "",
    val fieldErrors: Map<String, String> = emptyMap(),
    val generalError: String? = null,
    val isLoading: Boolean = false
)

data class RegisterSuccessEvent(
    val email: String,
    val message: String
)

class RegisterViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    private val _successEvent = MutableStateFlow<RegisterSuccessEvent?>(null)
    val successEvent: StateFlow<RegisterSuccessEvent?> = _successEvent.asStateFlow()

    private fun clearError(field: String) {
        _uiState.update { state ->
            state.copy(
                fieldErrors = state.fieldErrors - field,
                generalError = null
            )
        }
    }

    fun onNameChange(v: String) = _uiState.update { it.copy(name = v) }.also { clearError("name") }
    fun onSenombreChange(v: String) = _uiState.update { it.copy(senombre = v) }.also { clearError("senombre") }
    fun onApellidoChange(v: String) = _uiState.update { it.copy(apellido = v) }.also { clearError("apellido") }
    fun onSeapellidoChange(v: String) = _uiState.update { it.copy(seapellido = v) }.also { clearError("seapellido") }
    fun onTelefonoChange(v: String) = _uiState.update { it.copy(telefono = v) }.also { clearError("telefono") }
    fun onDireccionChange(v: String) = _uiState.update { it.copy(direccion = v) }.also { clearError("direccion") }
    fun onMunicipioSelected(m: MunicipioOption) = _uiState.update { it.copy(selectedMunicipio = m) }.also { clearError("municipio_id") }
    fun onEmailChange(v: String) = _uiState.update { it.copy(email = v) }.also { clearError("email") }
    fun onPasswordChange(v: String) = _uiState.update { it.copy(password = v) }.also { clearError("password") }
    fun onPasswordConfirmationChange(v: String) = _uiState.update { it.copy(passwordConfirmation = v) }.also { clearError("password_confirmation") }

    fun consumeSuccessEvent() {
        _successEvent.value = null
    }

    fun submitRegister() {
        val s = _uiState.value
        val errors = mutableMapOf<String, String>()

        if (s.name.trim().isEmpty()) errors["name"] = "Ingresa tu primer nombre."
        if (s.apellido.trim().isEmpty()) errors["apellido"] = "Ingresa tu primer apellido."
        if (s.telefono.trim().length < 7) errors["telefono"] = "Ingresa un teléfono válido."
        if (s.direccion.trim().isEmpty()) errors["direccion"] = "Ingresa tu dirección."
        val emailTrimmed = s.email.trim().lowercase()
        if (!Patterns.EMAIL_ADDRESS.matcher(emailTrimmed).matches()) {
            errors["email"] = "Ingresa un correo electrónico válido."
        }
        if (!isStrongPassword(s.password)) {
            errors["password"] = "Usa mínimo 8 caracteres con mayúscula, minúscula y número."
        }
        if (s.password != s.passwordConfirmation) {
            errors["password_confirmation"] = "Las contraseñas no coinciden."
        }

        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors, generalError = "Revisa los campos marcados.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, fieldErrors = emptyMap(), generalError = null) }
            val request = RegisterRequest(
                name = s.name.trim(),
                senombre = s.senombre.trim().takeIf { it.isNotEmpty() },
                apellido = s.apellido.trim(),
                seapellido = s.seapellido.trim().takeIf { it.isNotEmpty() },
                telefono = s.telefono.trim(),
                direccion = s.direccion.trim(),
                municipioId = s.selectedMunicipio.id,
                email = emailTrimmed,
                password = s.password,
                passwordConfirmation = s.passwordConfirmation
            )
            when (val result = authRepository.register(request)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    _successEvent.value = RegisterSuccessEvent(
                        email = emailTrimmed,
                        message = "Cuenta creada correctamente. Inicia sesión para recibir tu código de verificación 2FA."
                    )
                }
                is ApiResult.Error -> {
                    val mapped = result.error.fieldErrors.mapValues { (_, list) -> list.firstOrNull().orEmpty() }
                        .filterValues { it.isNotBlank() }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            fieldErrors = mapped,
                            generalError = result.error.message
                        )
                    }
                }
            }
        }
    }

    private fun isStrongPassword(password: String): Boolean {
        return password.length >= 8 &&
            password.any { it.isUpperCase() } &&
            password.any { it.isLowerCase() } &&
            password.any { it.isDigit() }
    }
}
