package com.onclick.app.data.repository

import android.os.Build
import com.onclick.app.core.network.ApiResult
import com.onclick.app.core.network.ApiService
import com.onclick.app.core.network.SessionExpiryNotifier
import com.onclick.app.core.network.safeApiCall
import com.onclick.app.core.storage.SessionManager
import com.onclick.app.data.model.ForgotPasswordRequest
import com.onclick.app.data.model.ForgotPasswordResponse
import com.onclick.app.data.model.HealthResponse
import com.onclick.app.data.model.LoginRequest
import com.onclick.app.data.model.LoginResponse
import com.onclick.app.data.model.MeResponse
import com.onclick.app.data.model.MessageResponse
import com.onclick.app.data.model.RegisterRequest
import com.onclick.app.data.model.RegisterResponse
import com.onclick.app.data.model.Resend2faRequest
import com.onclick.app.data.model.Resend2faResponse
import com.onclick.app.data.model.ResetPasswordCodeRequest
import com.onclick.app.data.model.Verify2faRequest
import com.onclick.app.data.model.Verify2faResponse

class AuthRepository(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun checkHealth(): ApiResult<HealthResponse> {
        return safeApiCall { apiService.health() }
    }

    suspend fun register(request: RegisterRequest): ApiResult<RegisterResponse> {
        return safeApiCall { apiService.register(request) }
    }

    suspend fun login(email: String, password: String): ApiResult<LoginResponse> {
        return safeApiCall {
            apiService.login(LoginRequest(email = email.trim(), password = password))
        }
    }

    suspend fun verify2fa(email: String, code: String): ApiResult<Verify2faResponse> {
        val deviceName = "android-${Build.MODEL}".take(100)
        val result = safeApiCall {
            apiService.verify2fa(
                Verify2faRequest(
                    email = email.trim(),
                    code = code.trim(),
                    deviceName = deviceName
                )
            )
        }
        if (result is ApiResult.Success) {
            sessionManager.saveSession(result.data.token, result.data.user)
        }
        return result
    }

    suspend fun resend2fa(email: String): ApiResult<Resend2faResponse> {
        return safeApiCall {
            apiService.resend2fa(Resend2faRequest(email = email.trim().lowercase()))
        }
    }

    suspend fun forgotPassword(email: String): ApiResult<ForgotPasswordResponse> {
        return safeApiCall {
            apiService.forgotPassword(ForgotPasswordRequest(email = email.trim()))
        }
    }

    suspend fun resetPasswordCode(
        email: String,
        code: String,
        password: String,
        passwordConfirmation: String
    ): ApiResult<MessageResponse> {
        return safeApiCall {
            apiService.resetPasswordCode(
                ResetPasswordCodeRequest(
                    email = email.trim(),
                    code = code.trim(),
                    password = password,
                    passwordConfirmation = passwordConfirmation
                )
            )
        }
    }

    suspend fun fetchMe(notifyOnUnauthorized: Boolean = true): ApiResult<MeResponse> {
        val result = safeApiCall(
            onUnauthorized = { error ->
                sessionManager.clearSession()
                if (notifyOnUnauthorized) {
                    SessionExpiryNotifier.notifyExpired(error.message)
                }
            }
        ) { apiService.me() }

        if (result is ApiResult.Success) {
            sessionManager.updateUser(result.data.user)
        }
        return result
    }

    suspend fun logout() {
        try {
            safeApiCall { apiService.logout() }
        } finally {
            sessionManager.clearSession()
        }
    }
}
