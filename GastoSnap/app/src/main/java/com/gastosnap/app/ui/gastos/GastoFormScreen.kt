package com.gastosnap.app.ui.gastos

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.gastosnap.app.R
import com.gastosnap.app.ui.components.ClickableReadOnlyField
import com.gastosnap.app.ui.components.DropdownField
import com.gastosnap.app.ui.components.LoadingDialog
import com.gastosnap.app.ui.components.ValidatedTextField
import com.gastosnap.app.util.GastoRules
import com.gastosnap.app.util.formatFecha
import java.io.File
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GastoFormScreen(
    viewModel: GastoFormViewModel,
    snackbar: SnackbarHostState,
    onMessage: (String) -> Unit,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showDatePicker by remember { mutableStateOf(false) }
    var showPermissionDenied by remember { mutableStateOf(false) }
    var pendingPath by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(state.message) {
        state.message?.let {
            onMessage(it)
            viewModel.messageShown()
        }
    }

    LaunchedEffect(state.saved) {
        if (state.saved) {
            onMessage("Gasto guardado correctamente")
            onSaved()
        }
    }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val path = pendingPath
        pendingPath = null
        if (path != null) {
            val file = File(path)
            if (success && file.exists()) viewModel.onFotoCapturada(file) else file.delete()
        }
    }

    fun launchCamera() {
        viewModel.capturasDir.mkdirs()
        val file = File.createTempFile("captura_", ".jpg", viewModel.capturasDir)
        pendingPath = file.absolutePath
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        try {
            takePicture.launch(uri)
        } catch (e: ActivityNotFoundException) {
            pendingPath = null
            file.delete()
            onMessage("No se encontró una aplicación de cámara en el dispositivo")
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCamera() else showPermissionDenied = true
    }

    fun onTakePhoto() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) launchCamera() else permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("Nuevo gasto") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Volver")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ValidatedTextField(
                value = state.descripcion,
                onValueChange = viewModel::onDescripcion,
                label = "Descripción",
                error = state.descripcionError,
                onTouched = { viewModel.touch(GastoField.Descripcion) },
                helper = "${state.descripcion.trim().length}/50",
            )
            ValidatedTextField(
                value = state.monto,
                onValueChange = viewModel::onMonto,
                label = "Monto (Q)",
                error = state.montoError,
                onTouched = { viewModel.touch(GastoField.Monto) },
                keyboardType = KeyboardType.Decimal,
            )
            DropdownField(
                label = "Categoría",
                value = state.categoria.orEmpty(),
                options = GastoRules.CATEGORIAS,
                onSelect = viewModel::onCategoria,
                error = state.categoriaError,
                onTouched = { viewModel.touch(GastoField.Categoria) },
            )
            ClickableReadOnlyField(
                value = state.fecha?.toString()?.let { formatFecha(it) }.orEmpty(),
                label = "Fecha",
                error = state.fechaError,
                onClick = { showDatePicker = true },
            )
            ValidatedTextField(
                value = state.nota,
                onValueChange = viewModel::onNota,
                label = if (state.notaRequerida) "Nota (obligatoria)" else "Nota (opcional)",
                error = state.notaError,
                onTouched = { viewModel.touch(GastoField.Nota) },
                helper = "${state.nota.trim().length}/150",
                singleLine = false,
                minLines = 3,
            )

            FotoSection(
                state = state,
                onTake = ::onTakePhoto,
                onRemove = viewModel::quitarFoto,
            )

            Button(
                onClick = viewModel::guardar,
                enabled = state.isValid && !state.saving,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Guardar") }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.fecha?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = {
                showDatePicker = false
                viewModel.touch(GastoField.Fecha)
            },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        viewModel.onFecha(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    showDatePicker = false
                    viewModel.touch(GastoField.Fecha)
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDatePicker = false
                    viewModel.touch(GastoField.Fecha)
                }) { Text("Cancelar") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showPermissionDenied) {
        AlertDialog(
            onDismissRequest = { showPermissionDenied = false },
            title = { Text("Permiso de cámara denegado") },
            text = {
                Text(
                    "Para fotografiar el recibo necesitas permitir el acceso a la cámara. " +
                        "Puedes habilitarlo desde los ajustes de la aplicación.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showPermissionDenied = false
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    )
                    context.startActivity(intent)
                }) { Text("Abrir ajustes") }
            },
            dismissButton = { TextButton(onClick = { showPermissionDenied = false }) { Text("Cancelar") } },
        )
    }

    LoadingDialog(visible = state.saving, message = "Guardando gasto...")
}

@Composable
private fun FotoSection(
    state: GastoFormState,
    onTake: () -> Unit,
    onRemove: () -> Unit,
) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Fotografía del recibo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

            val hint = state.fotoError
                ?: if (state.fotoRequerida) "Fotografía adjunta (obligatoria desde Q100.00)"
                else "Opcional para montos menores a Q100.00"
            Text(
                hint,
                style = MaterialTheme.typography.bodySmall,
                color = if (state.fotoError != null) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (state.processingPhoto) LinearProgressIndicator(Modifier.fillMaxWidth())

            state.foto?.let { file ->
                AsyncImage(
                    model = file,
                    contentDescription = "Vista previa del recibo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onTake, enabled = !state.processingPhoto) {
                    Icon(painterResource(R.drawable.ic_camera), contentDescription = null)
                    Text(
                        if (state.foto == null) "Tomar fotografía" else "Volver a tomar",
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                if (state.foto != null) {
                    TextButton(onClick = onRemove) { Text("Quitar") }
                }
            }
        }
    }
}
