package com.gastosnap.app.util

import java.time.LocalDate

object Validators {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val MONTO_REGEX = Regex("^\\d+(\\.\\d+)?$")

    fun nombre(value: String): String? =
        if (value.isBlank()) "El nombre es obligatorio" else null

    fun correo(value: String): String? = when {
        value.isBlank() -> "El correo es obligatorio"
        !EMAIL_REGEX.matches(value.trim()) -> "Ingresa un correo válido"
        else -> null
    }

    fun passwordRequerida(value: String): String? =
        if (value.isEmpty()) "La contraseña es obligatoria" else null

    fun passwordRegistro(value: String): String? = when {
        value.isEmpty() -> "La contraseña es obligatoria"
        value.length < 6 -> "Mínimo 6 caracteres"
        else -> null
    }

    fun confirmacion(password: String, confirm: String): String? = when {
        confirm.isEmpty() -> "Confirma tu contraseña"
        confirm != password -> "Las contraseñas no coinciden"
        else -> null
    }

    fun descripcion(value: String): String? {
        val text = value.trim()
        return when {
            text.isEmpty() -> "La descripción es obligatoria"
            text.length < 3 -> "Mínimo 3 caracteres"
            text.length > 50 -> "Máximo 50 caracteres"
            else -> null
        }
    }

    fun parseMonto(value: String): Double? {
        val text = value.trim().replace(',', '.')
        return if (MONTO_REGEX.matches(text)) text.toDoubleOrNull() else null
    }

    fun monto(value: String): String? {
        val text = value.trim().replace(',', '.')
        if (text.isEmpty()) return "El monto es obligatorio"
        if (!MONTO_REGEX.matches(text)) return "Ingresa un monto válido"
        if (text.substringAfter('.', "").length > 2) return "Máximo 2 decimales"
        val number = text.toDoubleOrNull() ?: return "Ingresa un monto válido"
        if (number <= 0.0) return "El monto debe ser mayor a 0"
        return null
    }

    fun categoria(value: String?): String? = when {
        value.isNullOrBlank() -> "Selecciona una categoría"
        value !in GastoRules.CATEGORIAS -> "Categoría no válida"
        else -> null
    }

    fun fechaNoFutura(value: LocalDate?, hoy: LocalDate = LocalDate.now()): String? = when {
        value == null -> "La fecha es obligatoria"
        value.isAfter(hoy) -> "La fecha no puede ser futura"
        else -> null
    }

    fun nota(value: String, categoria: String?): String? {
        val text = value.trim()
        return when {
            categoria == GastoRules.OTROS && text.isEmpty() ->
                "La nota es obligatoria cuando la categoría es Otros"
            text.length > 150 -> "Máximo 150 caracteres"
            else -> null
        }
    }

    fun foto(monto: Double?, tieneFoto: Boolean): String? =
        if (monto != null && monto >= GastoRules.FOTO_MINIMA_DESDE && !tieneFoto) {
            "La fotografía es obligatoria para montos desde Q100.00"
        } else null
}
