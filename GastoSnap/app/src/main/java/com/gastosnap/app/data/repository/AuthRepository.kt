package com.gastosnap.app.data.repository

import com.gastosnap.app.data.local.SessionStore
import com.gastosnap.app.data.remote.ApiResult
import com.gastosnap.app.data.remote.ApiService
import com.gastosnap.app.data.remote.LoginRequest
import com.gastosnap.app.data.remote.RegistroRequest
import com.gastosnap.app.data.remote.safeApiCall

class AuthRepository(
    private val api: ApiService,
    private val sessionStore: SessionStore,
) {
    suspend fun registrar(nombre: String, correo: String, password: String): ApiResult<Unit> =
        safeApiCall { api.registro(RegistroRequest(nombre, correo, password)) }

    suspend fun login(correo: String, password: String): ApiResult<Unit> =
        when (val result = safeApiCall { api.login(LoginRequest(correo, password)) }) {
            is ApiResult.Success -> {
                sessionStore.save(result.data.token, result.data.usuario)
                ApiResult.Success(Unit)
            }
            is ApiResult.Error -> result
        }

    suspend fun logout() = sessionStore.clear()
}
