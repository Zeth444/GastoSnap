package com.gastosnap.app.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gastosnap.app.ui.components.LoadingDialog
import com.gastosnap.app.ui.components.PasswordField
import com.gastosnap.app.ui.components.ValidatedTextField

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    snackbar: SnackbarHostState,
    onMessage: (String) -> Unit,
    onGoRegister: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.message) {
        state.message?.let {
            onMessage(it)
            viewModel.messageShown()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        ) {
            Text(
                "GastoSnap",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                "Controla tus gastos con la foto del recibo",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(16.dp))

            ValidatedTextField(
                value = state.correo,
                onValueChange = viewModel::onCorreo,
                label = "Correo",
                error = state.correoError,
                onTouched = { viewModel.touch(LoginField.Correo) },
                keyboardType = KeyboardType.Email,
            )
            PasswordField(
                value = state.password,
                onValueChange = viewModel::onPassword,
                label = "Contraseña",
                error = state.passwordError,
                onTouched = { viewModel.touch(LoginField.Password) },
            )
            Button(
                onClick = {
                    viewModel.login { onMessage("Sesión iniciada correctamente") }
                },
                enabled = state.isValid && !state.loading,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Iniciar sesión") }
            TextButton(onClick = onGoRegister, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("¿No tienes cuenta? Regístrate")
            }
        }
    }

    LoadingDialog(visible = state.loading, message = "Iniciando sesión...")
}

@Composable
fun RegisterScreen(
    viewModel: RegisterViewModel,
    snackbar: SnackbarHostState,
    onMessage: (String) -> Unit,
    onRegistered: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.message) {
        state.message?.let {
            onMessage(it)
            viewModel.messageShown()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        ) {
            Text(
                "Crear cuenta",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(8.dp))

            ValidatedTextField(
                value = state.nombre,
                onValueChange = viewModel::onNombre,
                label = "Nombre",
                error = state.nombreError,
                onTouched = { viewModel.touch(RegisterField.Nombre) },
            )
            ValidatedTextField(
                value = state.correo,
                onValueChange = viewModel::onCorreo,
                label = "Correo",
                error = state.correoError,
                onTouched = { viewModel.touch(RegisterField.Correo) },
                keyboardType = KeyboardType.Email,
            )
            PasswordField(
                value = state.password,
                onValueChange = viewModel::onPassword,
                label = "Contraseña (mínimo 6 caracteres)",
                error = state.passwordError,
                onTouched = { viewModel.touch(RegisterField.Password) },
            )
            PasswordField(
                value = state.confirmacion,
                onValueChange = viewModel::onConfirmacion,
                label = "Confirmar contraseña",
                error = state.confirmacionError,
                onTouched = { viewModel.touch(RegisterField.Confirmacion) },
            )
            Button(
                onClick = {
                    viewModel.registrar {
                        onMessage("Cuenta creada. Ahora inicia sesión")
                        onRegistered()
                    }
                },
                enabled = state.isValid && !state.loading,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Registrarme") }
            TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Ya tengo cuenta")
            }
        }
    }

    LoadingDialog(visible = state.loading, message = "Creando cuenta...")
}
