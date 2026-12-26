package com.onclick.app.core.network

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import com.onclick.app.data.model.AvailableSlotDto
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

data class ApiError(
    val code: Int? = null,
    val message: String,
    val errorCode: String? = null,
    val fieldErrors: Map<String, List<String>> = emptyMap(),
    val availableSlots: List<AvailableSlotDto> = emptyList(),
    val isNetworkOrTimeout: Boolean = false,
    val latencyMs: Long = 0L
) {
    fun firstFieldError(field: String): String? = fieldErrors[field]?.firstOrNull()
}

sealed class ApiResult<out T> {
    data class Success<T>(
        val data: T,
        val httpCode: Int = 200,
        val latencyMs: Long = 0L
    ) : ApiResult<T>()

    data class Error(val error: ApiError) : ApiResult<Nothing>()
}

object SessionExpiryNotifier {
    private val _events = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 1)
    val events: kotlinx.coroutines.flow.SharedFlow<String> = _events

    fun notifyExpired(message: String = "Tu sesión expiró. Inicia sesión nuevamente.") {
        _events.tryEmit(message)
    }
}

object ApiErrorParser {
    private val gson = Gson()
    private val slotListType = object : TypeToken<List<AvailableSlotDto>>() {}.type

    fun fromHttpResponse(code: Int, rawBody: String?, latencyMs: Long): ApiError {
        val parsed = parseJsonObject(rawBody)
        val serverMessage = parsed?.get("message")?.takeIf { !it.isJsonNull }?.asString?.trim()
        val errorCode = parsed?.get("code")?.takeIf { !it.isJsonNull }?.asString

        val fieldErrors = mutableMapOf<String, List<String>>()
        val errorsObj = parsed?.get("errors")?.takeIf { it.isJsonObject }?.asJsonObject
        errorsObj?.entrySet()?.forEach { (field, element) ->
            if (element.isJsonArray) {
                val list = element.asJsonArray.mapNotNull { item ->
                    item.takeIf { !it.isJsonNull }?.asString
                }
                if (list.isNotEmpty()) {
                    fieldErrors[field] = list
                }
            }
        }

        val availableSlots: List<AvailableSlotDto> = try {
            val slotsEl = parsed?.get("available_slots")
            if (slotsEl != null && slotsEl.isJsonArray) {
                gson.fromJson(slotsEl, slotListType)
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }

        val friendlyMessage = when (code) {
            401 -> serverMessage?.takeIf { it.isNotBlank() }
                ?: "Credenciales incorrectas o sesión expirada."
            403 -> serverMessage?.takeIf { it.isNotBlank() }
                ?: "No tienes permisos para realizar esta acción."
            404 -> serverMessage?.takeIf { it.isNotBlank() }
                ?: "No encontramos la información solicitada."
            409 -> serverMessage?.takeIf { it.isNotBlank() }
                ?: "Ese horario acaba de ocuparse. Elige otro bloque disponible."
            422 -> {
                val firstErr = fieldErrors.values.firstOrNull()?.firstOrNull()
                if (!firstErr.isNullOrBlank()) {
                    serverMessage?.takeIf { !isGenericLaravelValidationMessage(it) } ?: firstErr
                } else {
                    serverMessage?.takeIf { it.isNotBlank() }
                        ?: "Revisa los datos ingresados e inténtalo de nuevo."
                }
            }
            429 -> "Demasiados intentos en poco tiempo. Espera un momento antes de volver a intentar."
            in 500..599 -> "Ocurrió un problema en el servidor. Intenta de nuevo en unos segundos."
            else -> serverMessage?.takeIf { it.isNotBlank() }
                ?: "No pudimos completar la solicitud (código $code)."
        }

        return ApiError(
            code = code,
            message = friendlyMessage,
            errorCode = errorCode,
            fieldErrors = fieldErrors,
            availableSlots = availableSlots,
            isNetworkOrTimeout = false,
            latencyMs = latencyMs
        )
    }

    fun fromException(throwable: Throwable, latencyMs: Long): ApiError {
        val message = when (throwable) {
            is SocketTimeoutException ->
                "El servidor tardó demasiado en responder. Si está alojado en Render puede tardar hasta 45 s en despertar; inténtalo de nuevo."
            is UnknownHostException ->
                "Sin conexión o no se pudo resolver el servidor. Verifica tu internet y la URL configurada."
            is ConnectException ->
                "No se pudo conectar con el servidor. Verifica que Laravel esté encendido y accesible desde tu red."
            is IOException ->
                "Problema de conexión con el servidor. El servidor puede tardar hasta 45 s en despertar; vuelve a intentarlo."
            else ->
                "Ocurrió un error inesperado. Intenta nuevamente."
        }
        return ApiError(
            code = null,
            message = message,
            isNetworkOrTimeout = true,
            latencyMs = latencyMs
        )
    }

    private fun parseJsonObject(raw: String?): JsonObject? {
        if (raw.isNullOrBlank()) return null
        return try {
            gson.fromJson(raw, JsonObject::class.java)
        } catch (_: Exception) {
            null
        }
    }

    private fun isGenericLaravelValidationMessage(message: String): Boolean {
        return message.contains("validation", ignoreCase = true) ||
            message.contains("and ", ignoreCase = true) && message.contains("more error", ignoreCase = true)
    }
}

suspend fun <T> safeApiCall(
    onUnauthorized: (suspend (ApiError) -> Unit)? = null,
    call: suspend () -> Response<T>
): ApiResult<T> {
    val startMs = System.currentTimeMillis()
    return try {
        val response = call()
        val latency = System.currentTimeMillis() - startMs
        if (response.isSuccessful) {
            val body = response.body()
            if (body != null) {
                ApiResult.Success(data = body, httpCode = response.code(), latencyMs = latency)
            } else {
                ApiResult.Error(
                    ApiError(
                        code = response.code(),
                        message = "El servidor respondió sin contenido.",
                        latencyMs = latency
                    )
                )
            }
        } else {
            val rawError = response.errorBody()?.string()
            val apiError = ApiErrorParser.fromHttpResponse(response.code(), rawError, latency)
            if (response.code() == 401 && onUnauthorized != null) {
                onUnauthorized(apiError)
            }
            ApiResult.Error(apiError)
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Throwable) {
        val latency = System.currentTimeMillis() - startMs
        ApiResult.Error(ApiErrorParser.fromException(e, latency))
    }
}
