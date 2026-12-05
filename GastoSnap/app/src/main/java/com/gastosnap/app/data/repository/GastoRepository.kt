package com.gastosnap.app.data.repository

import com.gastosnap.app.data.local.SessionStore
import com.gastosnap.app.data.remote.ApiResult
import com.gastosnap.app.data.remote.ApiService
import com.gastosnap.app.data.remote.GastoDto
import com.gastosnap.app.data.remote.safeApiCall
import java.io.File
import java.time.LocalDate
import java.util.Locale
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody

class GastoRepository(
    private val api: ApiService,
    private val sessionStore: SessionStore,
) {
    private suspend fun onUnauthorized() = sessionStore.clear()

    suspend fun listar(): ApiResult<List<GastoDto>> =
        safeApiCall(onUnauthorized = ::onUnauthorized) { api.listarGastos() }

    suspend fun crear(
        descripcion: String,
        monto: Double,
        categoria: String,
        fecha: LocalDate,
        nota: String?,
        foto: File?,
    ): ApiResult<GastoDto> {
        val fotoPart = foto?.let {
            MultipartBody.Part.createFormData(
                name = "foto",
                filename = "recibo.jpg",
                body = it.asRequestBody("image/jpeg".toMediaType()),
            )
        }
        return safeApiCall(onUnauthorized = ::onUnauthorized) {
            api.crearGasto(
                descripcion = descripcion.asText(),
                monto = String.format(Locale.US, "%.2f", monto).asText(),
                categoria = categoria.asText(),
                fecha = fecha.toString().asText(),
                nota = nota?.asText(),
                foto = fotoPart,
            )
        }
    }

    suspend fun eliminar(id: String): ApiResult<Unit> =
        safeApiCall(onUnauthorized = ::onUnauthorized) { api.eliminarGasto(id) }

    private fun String.asText(): RequestBody = toRequestBody("text/plain; charset=utf-8".toMediaType())
}
