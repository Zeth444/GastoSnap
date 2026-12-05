package com.gastosnap.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gastosnap.app.AppContainer
import com.gastosnap.app.data.remote.ApiResult
import com.gastosnap.app.data.repository.AuthRepository
import com.gastosnap.app.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LoginField { Correo, Password }

data class LoginUiState(
    val correo: String = "",
    val password: String = "",
    val touched: Set<LoginField> = emptySet(),
    val loading: Boolean = false,
    val message: String? = null,
) {
    private val correoErrorRaw get() = Validators.correo(correo)
    private val passwordErrorRaw get() = Validators.passwordRequerida(password)

    val correoError get() = correoErrorRaw.takeIf { LoginField.Correo in touched }
    val passwordError get() = passwordErrorRaw.takeIf { LoginField.Password in touched }
    val isValid get() = correoErrorRaw == null && passwordErrorRaw == null
}

class LoginViewModel(private val repository: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onCorreo(value: String) = _state.update { it.copy(correo = value) }
    fun onPassword(value: String) = _state.update { it.copy(password = value) }
    fun touch(field: LoginField) = _state.update { it.copy(touched = it.touched + field) }
    fun messageShown() = _state.update { it.copy(message = null) }

    fun login(onSuccess: () -> Unit) {
        val current = _state.value
        if (!current.isValid || current.loading) return
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            when (val result = repository.login(current.correo.trim(), current.password)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(loading = false) }
                    onSuccess()
                }
                is ApiResult.Error -> _state.update { it.copy(loading = false, message = result.message) }
            }
        }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { LoginViewModel(container.authRepository) }
        }
    }
}

enum class RegisterField { Nombre, Correo, Password, Confirmacion }

data class RegisterUiState(
    val nombre: String = "",
    val correo: String = "",
    val password: String = "",
    val confirmacion: String = "",
    val touched: Set<RegisterField> = emptySet(),
    val loading: Boolean = false,
    val message: String? = null,
) {
    private val nombreErrorRaw get() = Validators.nombre(nombre)
    private val correoErrorRaw get() = Validators.correo(correo)
    private val passwordErrorRaw get() = Validators.passwordRegistro(password)
    private val confirmacionErrorRaw get() = Validators.confirmacion(password, confirmacion)

    val nombreError get() = nombreErrorRaw.takeIf { RegisterField.Nombre in touched }
    val correoError get() = correoErrorRaw.takeIf { RegisterField.Correo in touched }
    val passwordError get() = passwordErrorRaw.takeIf { RegisterField.Password in touched }
    val confirmacionError get() = confirmacionErrorRaw.takeIf { RegisterField.Confirmacion in touched }

    val isValid get() = nombreErrorRaw == null && correoErrorRaw == null &&
        passwordErrorRaw == null && confirmacionErrorRaw == null
}

class RegisterViewModel(private val repository: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(RegisterUiState())
    val state: StateFlow<RegisterUiState> = _state.asStateFlow()

    fun onNombre(value: String) = _state.update { it.copy(nombre = value) }
    fun onCorreo(value: String) = _state.update { it.copy(correo = value) }
    fun onPassword(value: String) = _state.update { it.copy(password = value) }
    fun onConfirmacion(value: String) = _state.update { it.copy(confirmacion = value) }
    fun touch(field: RegisterField) = _state.update { it.copy(touched = it.touched + field) }
    fun messageShown() = _state.update { it.copy(message = null) }

    fun registrar(onSuccess: () -> Unit) {
        val current = _state.value
        if (!current.isValid || current.loading) return
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            val result = repository.registrar(current.nombre.trim(), current.correo.trim(), current.password)
            when (result) {
                is ApiResult.Success -> {
                    _state.update { it.copy(loading = false) }
                    onSuccess()
                }
                is ApiResult.Error -> _state.update { it.copy(loading = false, message = result.message) }
            }
        }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { RegisterViewModel(container.authRepository) }
        }
    }
}
