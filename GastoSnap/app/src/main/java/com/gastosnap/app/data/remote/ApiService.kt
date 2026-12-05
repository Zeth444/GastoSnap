package com.gastosnap.app.data.remote

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path

interface ApiService {

    @POST("auth/registro")
    suspend fun registro(@Body body: RegistroRequest): Response<Unit>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<AuthResponse>

    @GET("gastos")
    suspend fun listarGastos(): Response<List<GastoDto>>

    @Multipart
    @POST("gastos")
    suspend fun crearGasto(
        @Part("descripcion") descripcion: RequestBody,
        @Part("monto") monto: RequestBody,
        @Part("categoria") categoria: RequestBody,
        @Part("fecha") fecha: RequestBody,
        @Part("nota") nota: RequestBody?,
        @Part foto: MultipartBody.Part?,
    ): Response<GastoDto>

    @DELETE("gastos/{id}")
    suspend fun eliminarGasto(@Path("id") id: String): Response<Unit>
}
