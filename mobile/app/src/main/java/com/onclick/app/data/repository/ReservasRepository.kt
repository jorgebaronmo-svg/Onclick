package com.onclick.app.data.repository

import com.onclick.app.core.network.ApiResult
import com.onclick.app.core.network.ApiService
import com.onclick.app.core.network.SessionExpiryNotifier
import com.onclick.app.core.network.safeApiCall
import com.onclick.app.core.storage.SessionManager
import com.onclick.app.data.model.CancelReservaRequest
import com.onclick.app.data.model.CreateReservaRequest
import com.onclick.app.data.model.DataResponse
import com.onclick.app.data.model.ListResponse
import com.onclick.app.data.model.ReservaDto

class ReservasRepository(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    private suspend fun handleUnauthorized(message: String) {
        sessionManager.clearSession()
        SessionExpiryNotifier.notifyExpired(message)
    }

    suspend fun getReservas(
        estado: String? = null,
        fecha: String? = null,
        canchaId: Int? = null
    ): ApiResult<ListResponse<ReservaDto>> {
        return safeApiCall(onUnauthorized = { handleUnauthorized(it.message) }) {
            apiService.getReservas(estado = estado, fecha = fecha, canchaId = canchaId)
        }
    }

    suspend fun createReserva(request: CreateReservaRequest): ApiResult<DataResponse<ReservaDto>> {
        return safeApiCall(onUnauthorized = { handleUnauthorized(it.message) }) {
            apiService.createReserva(request)
        }
    }

    suspend fun cancelReserva(reservaId: Int, motivo: String): ApiResult<DataResponse<ReservaDto>> {
        return safeApiCall(onUnauthorized = { handleUnauthorized(it.message) }) {
            apiService.cancelReserva(reservaId, CancelReservaRequest(motivo = motivo.trim()))
        }
    }
}
