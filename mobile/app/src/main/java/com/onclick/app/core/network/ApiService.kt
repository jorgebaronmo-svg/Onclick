package com.onclick.app.core.network

import com.onclick.app.data.model.AdminDeleteResponse
import com.onclick.app.data.model.CanchaDto
import com.onclick.app.data.model.CanchaRequest
import com.onclick.app.data.model.CancelReservaRequest
import com.onclick.app.data.model.CentroDeportivoDto
import com.onclick.app.data.model.CentroRequest
import com.onclick.app.data.model.CreateReservaRequest
import com.onclick.app.data.model.DashboardStatsDto
import com.onclick.app.data.model.DataResponse
import com.onclick.app.data.model.DisponibilidadResponse
import com.onclick.app.data.model.ForgotPasswordRequest
import com.onclick.app.data.model.ForgotPasswordResponse
import com.onclick.app.data.model.HealthResponse
import com.onclick.app.data.model.ListResponse
import com.onclick.app.data.model.LoginRequest
import com.onclick.app.data.model.LoginResponse
import com.onclick.app.data.model.MeResponse
import com.onclick.app.data.model.MessageResponse
import com.onclick.app.data.model.MunicipioDto
import com.onclick.app.data.model.RegisterRequest
import com.onclick.app.data.model.RegisterResponse
import com.onclick.app.data.model.Resend2faRequest
import com.onclick.app.data.model.Resend2faResponse
import com.onclick.app.data.model.ReservaDto
import com.onclick.app.data.model.ResetPasswordCodeRequest
import com.onclick.app.data.model.Verify2faRequest
import com.onclick.app.data.model.Verify2faResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Contrato Retrofit sincronizado con routes/api.php del backend Laravel Onclick.
 */
interface ApiService {

    // Públicos
    @GET("health")
    suspend fun health(): Response<HealthResponse>

    @GET("municipios")
    suspend fun getMunicipios(
        @Query("q") q: String? = null,
        @Query("limit") limit: Int? = null
    ): Response<ListResponse<MunicipioDto>>

    @POST("register")
    suspend fun register(@Body request: RegisterRequest): Response<RegisterResponse>

    @POST("login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("verify-2fa")
    suspend fun verify2fa(@Body request: Verify2faRequest): Response<Verify2faResponse>

    @POST("verify-2fa/resend")
    suspend fun resend2fa(@Body request: Resend2faRequest): Response<Resend2faResponse>

    @POST("forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): Response<ForgotPasswordResponse>

    @POST("reset-password-code")
    suspend fun resetPasswordCode(@Body request: ResetPasswordCodeRequest): Response<MessageResponse>

    // Protegidos (auth:sanctum)
    @POST("logout")
    suspend fun logout(): Response<MessageResponse>

    @GET("me")
    suspend fun me(): Response<MeResponse>

    @GET("centros-deportivos")
    suspend fun getCentrosDeportivos(
        @Query("ciudad") ciudad: String? = null,
        @Query("municipio_id") municipioId: Int? = null,
        @Query("include_inactive") includeInactive: Int? = null
    ): Response<ListResponse<CentroDeportivoDto>>

    @GET("canchas")
    suspend fun getCanchas(
        @Query("centro_deportivo_id") centroDeportivoId: Int? = null,
        @Query("ciudad") ciudad: String? = null,
        @Query("include_inactive") includeInactive: Int? = null
    ): Response<ListResponse<CanchaDto>>

    @GET("canchas/{id}/disponibilidad")
    suspend fun getDisponibilidad(
        @Path("id") canchaId: Int,
        @Query("fecha") fecha: String,
        @Query("duracion") duracion: Int = 1
    ): Response<DisponibilidadResponse>

    @GET("reservas")
    suspend fun getReservas(
        @Query("estado") estado: String? = null,
        @Query("fecha") fecha: String? = null,
        @Query("cancha_id") canchaId: Int? = null
    ): Response<ListResponse<ReservaDto>>

    @POST("reservas")
    suspend fun createReserva(
        @Body request: CreateReservaRequest
    ): Response<DataResponse<ReservaDto>>

    @PATCH("reservas/{id}/cancelar")
    suspend fun cancelReserva(
        @Path("id") reservaId: Int,
        @Body request: CancelReservaRequest
    ): Response<DataResponse<ReservaDto>>

    // Exclusivos de Administrador (auth:sanctum + role:Administrador)
    @GET("admin/dashboard/stats")
    suspend fun getAdminDashboardStats(): Response<DataResponse<DashboardStatsDto>>

    @POST("admin/centros-deportivos")
    suspend fun createCentro(
        @Body request: CentroRequest
    ): Response<DataResponse<CentroDeportivoDto>>

    @PUT("admin/centros-deportivos/{id}")
    suspend fun updateCentro(
        @Path("id") id: Int,
        @Body request: CentroRequest
    ): Response<DataResponse<CentroDeportivoDto>>

    @PATCH("admin/centros-deportivos/{id}/estado")
    suspend fun toggleCentroEstado(
        @Path("id") id: Int
    ): Response<DataResponse<CentroDeportivoDto>>

    @DELETE("admin/centros-deportivos/{id}")
    suspend fun deleteCentro(
        @Path("id") id: Int
    ): Response<AdminDeleteResponse<CentroDeportivoDto>>

    @POST("admin/canchas")
    suspend fun createCancha(
        @Body request: CanchaRequest
    ): Response<DataResponse<CanchaDto>>

    @PUT("admin/canchas/{id}")
    suspend fun updateCancha(
        @Path("id") id: Int,
        @Body request: CanchaRequest
    ): Response<DataResponse<CanchaDto>>

    @PATCH("admin/canchas/{id}/estado")
    suspend fun toggleCanchaEstado(
        @Path("id") id: Int
    ): Response<DataResponse<CanchaDto>>

    @DELETE("admin/canchas/{id}")
    suspend fun deleteCancha(
        @Path("id") id: Int
    ): Response<AdminDeleteResponse<CanchaDto>>
}
