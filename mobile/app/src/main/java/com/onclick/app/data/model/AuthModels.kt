package com.onclick.app.data.model

import com.google.gson.annotations.SerializedName

enum class UserRole(val apiValue: String, val label: String) {
    USUARIO("Usuario", "Usuario"),
    ADMINISTRADOR("Administrador", "Administrador");

    companion object {
        fun fromApi(raw: String?): UserRole = when (raw) {
            "Administrador", "SuperAdmin" -> ADMINISTRADOR
            else -> USUARIO
        }
    }
}

data class UserDto(
    val id: Int,
    val name: String,
    val senombre: String? = null,
    val apellido: String,
    val seapellido: String? = null,
    val telefono: String,
    val direccion: String,
    val email: String,
    @SerializedName("municipio_id") val municipioId: Int? = null,
    val role: String = UserRole.USUARIO.apiValue,
    val activo: Boolean = true
) {
    val fullName: String
        get() = listOfNotNull(
            name.takeIf { it.isNotBlank() },
            senombre?.takeIf { it.isNotBlank() },
            apellido.takeIf { it.isNotBlank() },
            seapellido?.takeIf { it.isNotBlank() }
        ).joinToString(" ")

    val shortName: String
        get() = listOfNotNull(
            name.takeIf { it.isNotBlank() },
            apellido.takeIf { it.isNotBlank() }
        ).joinToString(" ")

    val userRole: UserRole
        get() = UserRole.fromApi(role)

    val initials: String
        get() = (name.firstOrNull()?.uppercase() ?: "") + (apellido.firstOrNull()?.uppercase() ?: "")
}

data class UserSession(
    val token: String,
    val user: UserDto
)

data class HealthResponse(
    val status: String,
    val app: String? = null,
    val version: String? = null,
    val timestamp: String? = null
)

data class MessageResponse(
    val message: String
)

data class RegisterRequest(
    val name: String,
    val senombre: String? = null,
    val apellido: String,
    val seapellido: String? = null,
    val telefono: String,
    val direccion: String,
    @SerializedName("municipio_id") val municipioId: Int,
    val email: String,
    val password: String,
    @SerializedName("password_confirmation") val passwordConfirmation: String
)

data class RegisterResponse(
    val message: String,
    val user: UserDto
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class LoginResponse(
    @SerializedName("requires_2fa") val requires2fa: Boolean = true,
    val message: String,
    @SerializedName("mail_sent") val mailSent: Boolean = true,
    val email: String,
    @SerializedName("expires_in_minutes") val expiresInMinutes: Int = 10
)

data class Verify2faRequest(
    val email: String,
    val code: String,
    @SerializedName("device_name") val deviceName: String
)

data class Verify2faResponse(
    val message: String,
    val token: String,
    @SerializedName("token_type") val tokenType: String = "Bearer",
    val role: String,
    val user: UserDto
)

data class ForgotPasswordRequest(
    val email: String
)

data class ForgotPasswordResponse(
    val message: String,
    @SerializedName("mail_sent") val mailSent: Boolean = true,
    @SerializedName("expires_in_minutes") val expiresInMinutes: Int = 10
)

data class ResetPasswordCodeRequest(
    val email: String,
    val code: String,
    val password: String,
    @SerializedName("password_confirmation") val passwordConfirmation: String
)

data class MeResponse(
    val user: UserDto
)
