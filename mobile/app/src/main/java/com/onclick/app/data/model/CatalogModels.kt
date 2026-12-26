package com.onclick.app.data.model

import com.google.gson.annotations.SerializedName

data class ListResponse<T>(
    val data: List<T> = emptyList()
)

data class DataResponse<T>(
    val message: String? = null,
    val data: T
)

data class CentroDeportivoDto(
    val id: Int,
    val nombre: String,
    val direccion: String,
    val telefono: String? = null,
    @SerializedName("numero_canchas") val numeroCanchas: Int = 0,
    val descripcion: String? = null,
    val parqueadero: String? = null,
    @SerializedName("municipio_id") val municipioId: Int? = null,
    val ciudad: String? = null,
    val departamento: String? = null,
    @SerializedName("imagen_url") val imagenUrl: String? = null,
    val activo: Boolean = true
)

data class CanchaDto(
    val id: Int,
    @SerializedName("centro_deportivo_id") val centroDeportivoId: Int? = null,
    val sede: String? = null,
    val ciudad: String? = null,
    val nombre: String,
    val precio: Int,
    val descripcion: String? = null,
    @SerializedName("imagen_url") val imagenUrl: String? = null,
    val activo: Boolean = true
)

data class BloqueHorarioDto(
    @SerializedName("hora_inicio") val horaInicio: String,
    @SerializedName("hora_fin") val horaFin: String,
    val estado: String,
    @SerializedName("motivo_bloqueo") val motivoBloqueo: String? = null
)

data class AvailableSlotDto(
    @SerializedName("hora_inicio") val horaInicio: String,
    @SerializedName("hora_fin") val horaFin: String
)

data class DisponibilidadResponse(
    @SerializedName("cancha_id") val canchaId: Int,
    @SerializedName("cancha_nombre") val canchaNombre: String,
    val sede: String? = null,
    @SerializedName("precio_hora") val precioHora: Int,
    val fecha: String,
    val bloques: List<BloqueHorarioDto> = emptyList(),
    @SerializedName("available_slots") val availableSlots: List<AvailableSlotDto> = emptyList()
)
