package com.onclick.app.data.model

import com.google.gson.annotations.SerializedName

data class MunicipioDto(
    val id: Int,
    val nombre: String,
    @SerializedName("departamento_id") val departamentoId: Int? = null,
    val departamento: String? = null
) {
    val displayLabel: String
        get() = if (!departamento.isNullOrBlank()) "$nombre ($departamento)" else nombre
}

data class CentroRequest(
    val nombre: String,
    val direccion: String,
    val telefono: String,
    @SerializedName("numero_canchas") val numeroCanchas: Int,
    @SerializedName("municipio_id") val municipioId: Int,
    val descripcion: String? = null,
    val parqueadero: String,
    val activo: Boolean = true
)

data class CanchaRequest(
    @SerializedName("centro_deportivo_id") val centroDeportivoId: Int,
    val nombre: String,
    val precio: Int,
    val descripcion: String? = null,
    val activo: Boolean = true
)

data class AdminDeleteResponse<T>(
    val message: String,
    val action: String = "deleted",
    @SerializedName("dependencies_count") val dependenciesCount: Int = 0,
    val data: T? = null
)

data class Resend2faRequest(
    val email: String
)

data class Resend2faResponse(
    val message: String,
    @SerializedName("mail_sent") val mailSent: Boolean = false,
    @SerializedName("expires_in_minutes") val expiresInMinutes: Int = 10,
    @SerializedName("retry_after_seconds") val retryAfterSeconds: Int? = null
)

data class DashboardStatsDto(
    val kpis: DashboardKpisDto = DashboardKpisDto(),
    @SerializedName("ingresos_por_mes") val ingresosPorMes: List<MonthlyRevenueDto> = emptyList(),
    @SerializedName("canchas_mas_solicitadas") val canchasMasSolicitadas: List<TopCanchaDto> = emptyList(),
    @SerializedName("demanda_por_dia") val demandaPorDia: List<WeekdayDemandDto> = emptyList(),
    @SerializedName("generado_en") val generadoEn: String? = null
)

data class DashboardKpisDto(
    @SerializedName("ingresos_mes_actual") val ingresosMesActual: Double = 0.0,
    @SerializedName("ingresos_total_acumulado") val ingresosTotalAcumulado: Double = 0.0,
    @SerializedName("pagos_pendientes") val pagosPendientes: Int = 0,
    @SerializedName("reservas_hoy") val reservasHoy: Int = 0,
    @SerializedName("reservas_mes_actual") val reservasMesActual: Int = 0,
    @SerializedName("reservas_mes_desglose") val reservasMesDesglose: ReservasDesgloseDto = ReservasDesgloseDto(),
    @SerializedName("sedes_activas") val sedesActivas: Int = 0,
    @SerializedName("sedes_total") val sedesTotal: Int = 0,
    @SerializedName("canchas_activas") val canchasActivas: Int = 0,
    @SerializedName("canchas_total") val canchasTotal: Int = 0,
    @SerializedName("usuarios_total") val usuariosTotal: Int = 0
)

data class ReservasDesgloseDto(
    val confirmadas: Int = 0,
    val pendientes: Int = 0,
    val canceladas: Int = 0,
    val finalizadas: Int = 0
)

data class MonthlyRevenueDto(
    val key: String = "",
    val label: String = "",
    @SerializedName("full_label") val fullLabel: String = "",
    val total: Double = 0.0,
    @SerializedName("cantidad_pagos") val cantidadPagos: Int = 0
)

data class TopCanchaDto(
    @SerializedName("cancha_id") val canchaId: Int = 0,
    val nombre: String = "",
    val sede: String = "",
    @SerializedName("reservas_count") val reservasCount: Int = 0,
    val ingresos: Double = 0.0
)

data class WeekdayDemandDto(
    @SerializedName("day_iso") val dayIso: Int = 1,
    val key: String = "",
    val label: String = "",
    @SerializedName("full_label") val fullLabel: String = "",
    @SerializedName("reservas_count") val reservasCount: Int = 0
)
