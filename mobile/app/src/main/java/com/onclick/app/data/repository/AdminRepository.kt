package com.onclick.app.data.repository

import com.onclick.app.core.network.ApiResult
import com.onclick.app.core.network.ApiService
import com.onclick.app.core.network.SessionExpiryNotifier
import com.onclick.app.core.network.safeApiCall
import com.onclick.app.core.storage.SessionManager
import com.onclick.app.data.model.AdminDeleteResponse
import com.onclick.app.data.model.CanchaDto
import com.onclick.app.data.model.CanchaRequest
import com.onclick.app.data.model.CentroDeportivoDto
import com.onclick.app.data.model.CentroRequest
import com.onclick.app.data.model.DashboardStatsDto
import com.onclick.app.data.model.DataResponse
import com.onclick.app.data.model.ListResponse
import com.onclick.app.data.model.MunicipioDto

class AdminRepository(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    private suspend fun handleUnauthorized(message: String) {
        sessionManager.clearSession()
        SessionExpiryNotifier.notifyExpired(message)
    }

    suspend fun getDashboardStats(): ApiResult<DataResponse<DashboardStatsDto>> {
        return safeApiCall(onUnauthorized = { handleUnauthorized(it.message) }) {
            apiService.getAdminDashboardStats()
        }
    }

    suspend fun getMunicipios(query: String? = null): ApiResult<ListResponse<MunicipioDto>> {
        return safeApiCall {
            apiService.getMunicipios(q = query)
        }
    }

    suspend fun getCentrosAdmin(): ApiResult<ListResponse<CentroDeportivoDto>> {
        return safeApiCall(onUnauthorized = { handleUnauthorized(it.message) }) {
            apiService.getCentrosDeportivos(includeInactive = 1)
        }
    }

    suspend fun createCentro(request: CentroRequest): ApiResult<DataResponse<CentroDeportivoDto>> {
        return safeApiCall(onUnauthorized = { handleUnauthorized(it.message) }) {
            apiService.createCentro(request)
        }
    }

    suspend fun updateCentro(id: Int, request: CentroRequest): ApiResult<DataResponse<CentroDeportivoDto>> {
        return safeApiCall(onUnauthorized = { handleUnauthorized(it.message) }) {
            apiService.updateCentro(id, request)
        }
    }

    suspend fun toggleCentroEstado(id: Int): ApiResult<DataResponse<CentroDeportivoDto>> {
        return safeApiCall(onUnauthorized = { handleUnauthorized(it.message) }) {
            apiService.toggleCentroEstado(id)
        }
    }

    suspend fun deleteCentro(id: Int): ApiResult<AdminDeleteResponse<CentroDeportivoDto>> {
        return safeApiCall(onUnauthorized = { handleUnauthorized(it.message) }) {
            apiService.deleteCentro(id)
        }
    }

    suspend fun getCanchasAdmin(centroDeportivoId: Int? = null): ApiResult<ListResponse<CanchaDto>> {
        return safeApiCall(onUnauthorized = { handleUnauthorized(it.message) }) {
            apiService.getCanchas(centroDeportivoId = centroDeportivoId, includeInactive = 1)
        }
    }

    suspend fun createCancha(request: CanchaRequest): ApiResult<DataResponse<CanchaDto>> {
        return safeApiCall(onUnauthorized = { handleUnauthorized(it.message) }) {
            apiService.createCancha(request)
        }
    }

    suspend fun updateCancha(id: Int, request: CanchaRequest): ApiResult<DataResponse<CanchaDto>> {
        return safeApiCall(onUnauthorized = { handleUnauthorized(it.message) }) {
            apiService.updateCancha(id, request)
        }
    }

    suspend fun toggleCanchaEstado(id: Int): ApiResult<DataResponse<CanchaDto>> {
        return safeApiCall(onUnauthorized = { handleUnauthorized(it.message) }) {
            apiService.toggleCanchaEstado(id)
        }
    }

    suspend fun deleteCancha(id: Int): ApiResult<AdminDeleteResponse<CanchaDto>> {
        return safeApiCall(onUnauthorized = { handleUnauthorized(it.message) }) {
            apiService.deleteCancha(id)
        }
    }
}
