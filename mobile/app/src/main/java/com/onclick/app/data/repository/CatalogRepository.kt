package com.onclick.app.data.repository

import com.onclick.app.core.network.ApiResult
import com.onclick.app.core.network.ApiService
import com.onclick.app.core.network.SessionExpiryNotifier
import com.onclick.app.core.network.safeApiCall
import com.onclick.app.core.storage.SessionManager
import com.onclick.app.data.model.CanchaDto
import com.onclick.app.data.model.CentroDeportivoDto
import com.onclick.app.data.model.DisponibilidadResponse
import com.onclick.app.data.model.ListResponse

class CatalogRepository(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    private suspend fun handleUnauthorized(message: String) {
        sessionManager.clearSession()
        SessionExpiryNotifier.notifyExpired(message)
    }

    suspend fun getCentrosDeportivos(
        ciudad: String? = null,
        municipioId: Int? = null
    ): ApiResult<ListResponse<CentroDeportivoDto>> {
        return safeApiCall(onUnauthorized = { handleUnauthorized(it.message) }) {
            apiService.getCentrosDeportivos(ciudad = ciudad, municipioId = municipioId)
        }
    }

    suspend fun getCanchas(
        centroDeportivoId: Int? = null,
        ciudad: String? = null
    ): ApiResult<ListResponse<CanchaDto>> {
        return safeApiCall(onUnauthorized = { handleUnauthorized(it.message) }) {
            apiService.getCanchas(centroDeportivoId = centroDeportivoId, ciudad = ciudad)
        }
    }

    suspend fun getDisponibilidad(
        canchaId: Int,
        fecha: String,
        duracion: Int = 1
    ): ApiResult<DisponibilidadResponse> {
        return safeApiCall(onUnauthorized = { handleUnauthorized(it.message) }) {
            apiService.getDisponibilidad(canchaId = canchaId, fecha = fecha, duracion = duracion)
        }
    }
}
