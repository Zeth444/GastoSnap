package com.gastosnap.app.data.remote

import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.Response

sealed interface ApiResult<out T> {
    data class Success<out T>(val data: T) : ApiResult<T>
    data class Error(val message: String, val code: Int? = null) : ApiResult<Nothing>
}

val AppJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
    explicitNulls = false
}

suspend fun <T> safeApiCall(
    onUnauthorized: suspend () -> Unit = {},
    call: suspend () -> Response<T>,
): ApiResult<T> = try {
    val response = call()
    if (response.isSuccessful) {
        @Suppress("UNCHECKED_CAST")
        val body = response.body() as T
        ApiResult.Success(body)
    } else {
        val code = response.code()
        if (code == 401) onUnauthorized()
        ApiResult.Error(errorMessage(response.errorBody()?.string(), code), code)
    }
} catch (e: CancellationException) {
    throw e
} catch (e: IOException) {
    ApiResult.Error("No se pudo conectar con el servidor. Verifica tu conexión.")
} catch (e: SerializationException) {
    ApiResult.Error("Respuesta inesperada del servidor.")
} catch (e: Exception) {
    ApiResult.Error("Ocurrió un error inesperado.")
}

private fun errorMessage(body: String?, code: Int): String {
    val fromBody = body?.let {
        try {
            val error = AppJson.decodeFromString<ApiError>(it)
            error.mensaje ?: error.message ?: error.error
        } catch (e: SerializationException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }
    }
    return fromBody?.takeIf { it.isNotBlank() } ?: when (code) {
        401 -> "Credenciales inválidas o sesión expirada"
        404 -> "No se encontró el recurso solicitado"
        409 -> "Ya existe un registro con esos datos"
        422 -> "Los datos enviados no son válidos"
        else -> "Error del servidor ($code)"
    }
}
