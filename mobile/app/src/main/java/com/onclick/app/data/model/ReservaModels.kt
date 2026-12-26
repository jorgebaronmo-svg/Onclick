package com.onclick.app.data.model

import com.google.gson.annotations.SerializedName

data class PagoDto(
    val id: Int,
    @SerializedName("estado_pago") val estadoPago: String,
    @SerializedName("metodo_pago") val metodoPago: String,
    @SerializedName("codigo_transaccion") val codigoTransaccion: String? = null,
    @SerializedName("fecha_pago") val fechaPago: String? = null,
    val monto: Double = 0.0
)

data class ReservaDto(
    val id: Int,
    @SerializedName("codigo_comprobante") val codigoComprobante: String? = null,
    @SerializedName("cancha_id") val canchaId: Int,
    @SerializedName("cancha_nombre") val canchaNombre: String? = null,
    val sede: String? = null,
    val ciudad: String? = null,
    @SerializedName("nombre_cliente") val nombreCliente: String? = null,
    @SerializedName("telefono_cliente") val telefonoCliente: String? = null,
    @SerializedName("email_cliente") val emailCliente: String? = null,
    @SerializedName("fecha_reserva") val fechaReserva: String? = null,
    val duracion: Int = 1,
    @SerializedName("total_precio") val totalPrecio: Double = 0.0,
    val estado: String = "confirmada",
    @SerializedName("motivo_cancelacion") val motivoCancelacion: String? = null,
    val pago: PagoDto? = null
)

data class CreateReservaRequest(
    @SerializedName("cancha_id") val canchaId: Int,
    val fecha: String,
    @SerializedName("hora_inicio") val horaInicio: String,
    val duracion: Int,
    @SerializedName("metodo_pago") val metodoPago: String,
    @SerializedName("referencia_pago") val referenciaPago: String? = null
)

data class CancelReservaRequest(
    val motivo: String
)

object PaymentMethods {
    const val EFECTIVO = "Efectivo"
    const val NEQUI = "Nequi"
    const val DAVIPLATA = "Daviplata"
    const val PSE = "PSE"
    const val TARJETA = "Tarjeta"

    val all: List<String> = listOf(EFECTIVO, NEQUI, DAVIPLATA, PSE, TARJETA)
    val digital: Set<String> = setOf(NEQUI, DAVIPLATA, PSE, TARJETA)
}
