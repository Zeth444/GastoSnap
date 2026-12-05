package com.gastosnap.app.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class RegistroRequest(val nombre: String, val correo: String, val password: String)

@Serializable
data class LoginRequest(val correo: String, val password: String)

@Serializable
data class UsuarioDto(val id: String = "", val nombre: String = "", val correo: String = "")

@Serializable
data class AuthResponse(val token: String, val usuario: UsuarioDto = UsuarioDto())

@Serializable
data class GastoDto(
    val id: String,
    val descripcion: String,
    val monto: Double,
    val categoria: String,
    val fecha: String,
    val nota: String? = null,
    val fotoUrl: String? = null,
)

@Serializable
data class ApiError(
    val mensaje: String? = null,
    val message: String? = null,
    val error: String? = null,
)
