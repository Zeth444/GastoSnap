package com.gastosnap.app.ui.gastos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.gastosnap.app.AppConfig
import com.gastosnap.app.R
import com.gastosnap.app.data.remote.GastoDto
import com.gastosnap.app.ui.components.DropdownField
import com.gastosnap.app.ui.components.LoadingDialog
import com.gastosnap.app.util.GastoRules
import com.gastosnap.app.util.formatFecha
import com.gastosnap.app.util.formatMoney
import com.gastosnap.app.util.resolveMediaUrl

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GastoListScreen(
    viewModel: GastoListViewModel,
    nombre: String,
    snackbar: SnackbarHostState,
    onMessage: (String) -> Unit,
    onAdd: () -> Unit,
    onLogout: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmLogout by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.cargar() }

    LaunchedEffect(state.message) {
        state.message?.let {
            onMessage(it)
            viewModel.messageShown()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            nombre,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text("Carné •••• ${AppConfig.carnetUltimos4}", style = MaterialTheme.typography.bodySmall)
                    }
                },
                actions = {
                    IconButton(onClick = { confirmLogout = true }) {
                        Icon(painterResource(R.drawable.ic_logout), contentDescription = "Cerrar sesión")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = "Agregar gasto")
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.loading && state.gastos.isNotEmpty()) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }

            TotalCard(
                total = state.total,
                count = state.filtrados.size,
                filtro = state.filtro,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
            )

            DropdownField(
                label = "Filtrar por categoría",
                value = state.filtro,
                options = listOf(GastoRules.TODAS) + GastoRules.CATEGORIAS,
                onSelect = viewModel::setFiltro,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )

            when {
                state.loading && state.gastos.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator()
                }

                state.filtrados.isEmpty() -> EmptyState(
                    loadError = state.loadError && state.gastos.isEmpty(),
                    hayFiltro = state.filtro != GastoRules.TODAS && state.gastos.isNotEmpty(),
                    onRetry = viewModel::cargar,
                )

                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.filtrados, key = { it.id }) { gasto ->
                        GastoCard(gasto = gasto, onDelete = { viewModel.solicitarEliminar(gasto) })
                    }
                }
            }
        }
    }

    state.pendingDelete?.let { gasto ->
        AlertDialog(
            onDismissRequest = viewModel::cancelarEliminar,
            title = { Text("Eliminar gasto") },
            text = { Text("¿Seguro que deseas eliminar \"${gasto.descripcion}\" por ${formatMoney(gasto.monto)}?") },
            confirmButton = { TextButton(onClick = viewModel::confirmarEliminar) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = viewModel::cancelarEliminar) { Text("Cancelar") } },
        )
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("Cerrar sesión") },
            text = { Text("¿Deseas cerrar tu sesión?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmLogout = false
                    onLogout()
                }) { Text("Cerrar sesión") }
            },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Cancelar") } },
        )
    }

    LoadingDialog(visible = state.deleting, message = "Eliminando gasto...")
}

@Composable
private fun TotalCard(total: Double, count: Int, filtro: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "Total acumulado · $filtro",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                formatMoney(total),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                "$count ${if (count == 1) "gasto" else "gastos"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun GastoCard(gasto: GastoDto, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val thumbModifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp))
            if (gasto.fotoUrl.isNullOrBlank()) {
                Box(
                    modifier = thumbModifier.background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Sin foto", style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                }
            } else {
                AsyncImage(
                    model = resolveMediaUrl(gasto.fotoUrl, AppConfig.apiBaseUrl),
                    contentDescription = "Recibo de ${gasto.descripcion}",
                    contentScale = ContentScale.Crop,
                    modifier = thumbModifier,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    gasto.descripcion,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    formatMoney(gasto.monto),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(formatFecha(gasto.fecha), style = MaterialTheme.typography.bodySmall)
                AssistChip(onClick = {}, label = { Text(gasto.categoria) })
            }
            IconButton(onClick = onDelete) {
                Icon(painterResource(R.drawable.ic_delete), contentDescription = "Eliminar gasto")
            }
        }
    }
}

@Composable
private fun EmptyState(loadError: Boolean, hayFiltro: Boolean, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        val text = when {
            loadError -> "No se pudieron cargar tus gastos."
            hayFiltro -> "No hay gastos en esta categoría."
            else -> "Aún no tienes gastos registrados. Toca + para agregar el primero."
        }
        Text(text, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        if (loadError) Button(onClick = onRetry) { Text("Reintentar") }
    }
}
