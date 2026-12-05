package com.gastosnap.app.ui.gastos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gastosnap.app.AppContainer
import com.gastosnap.app.data.remote.ApiResult
import com.gastosnap.app.data.remote.GastoDto
import com.gastosnap.app.data.repository.GastoRepository
import com.gastosnap.app.util.GastoRules
import com.gastosnap.app.util.ImageProcessor
import com.gastosnap.app.util.Validators
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GastoListState(
    val gastos: List<GastoDto> = emptyList(),
    val loading: Boolean = true,
    val loadError: Boolean = false,
    val filtro: String = GastoRules.TODAS,
    val pendingDelete: GastoDto? = null,
    val deleting: Boolean = false,
    val message: String? = null,
) {
    val filtrados: List<GastoDto>
        get() = if (filtro == GastoRules.TODAS) gastos else gastos.filter { it.categoria == filtro }

    val total: Double
        get() = filtrados.sumOf { it.monto }
}

class GastoListViewModel(private val repository: GastoRepository) : ViewModel() {
    private val _state = MutableStateFlow(GastoListState())
    val state: StateFlow<GastoListState> = _state.asStateFlow()

    fun cargar() {
        _state.update { it.copy(loading = true, loadError = false) }
        viewModelScope.launch {
            when (val result = repository.listar()) {
                is ApiResult.Success -> _state.update {
                    it.copy(gastos = result.data.sortedByDescending { g -> g.fecha }, loading = false)
                }
                is ApiResult.Error -> _state.update {
                    it.copy(loading = false, loadError = true, message = result.message)
                }
            }
        }
    }

    fun setFiltro(value: String) = _state.update { it.copy(filtro = value) }
    fun solicitarEliminar(gasto: GastoDto) = _state.update { it.copy(pendingDelete = gasto) }
    fun cancelarEliminar() = _state.update { it.copy(pendingDelete = null) }
    fun messageShown() = _state.update { it.copy(message = null) }

    fun confirmarEliminar() {
        val gasto = _state.value.pendingDelete ?: return
        _state.update { it.copy(pendingDelete = null, deleting = true) }
        viewModelScope.launch {
            when (val result = repository.eliminar(gasto.id)) {
                is ApiResult.Success -> _state.update {
                    it.copy(
                        gastos = it.gastos.filterNot { g -> g.id == gasto.id },
                        deleting = false,
                        message = "Gasto eliminado",
                    )
                }
                is ApiResult.Error -> _state.update { it.copy(deleting = false, message = result.message) }
            }
        }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { GastoListViewModel(container.gastoRepository) }
        }
    }
}

enum class GastoField { Descripcion, Monto, Categoria, Fecha, Nota }

data class GastoFormState(
    val descripcion: String = "",
    val monto: String = "",
    val categoria: String? = null,
    val fecha: LocalDate? = null,
    val nota: String = "",
    val foto: File? = null,
    val touched: Set<GastoField> = emptySet(),
    val processingPhoto: Boolean = false,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val message: String? = null,
) {
    val montoNumber: Double? get() = Validators.parseMonto(monto)

    private val descripcionRaw get() = Validators.descripcion(descripcion)
    private val montoRaw get() = Validators.monto(monto)
    private val categoriaRaw get() = Validators.categoria(categoria)
    private val fechaRaw get() = Validators.fechaNoFutura(fecha)
    private val notaRaw get() = Validators.nota(nota, categoria)

    val descripcionError get() = descripcionRaw.takeIf { GastoField.Descripcion in touched }
    val montoError get() = montoRaw.takeIf { GastoField.Monto in touched }
    val categoriaError get() = categoriaRaw.takeIf { GastoField.Categoria in touched }
    val fechaError get() = fechaRaw.takeIf { GastoField.Fecha in touched }
    val notaError get() = notaRaw.takeIf { GastoField.Nota in touched }

    val notaRequerida get() = categoria == GastoRules.OTROS
    val fotoRequerida get() = (montoNumber ?: 0.0) >= GastoRules.FOTO_MINIMA_DESDE
    val fotoError get() = Validators.foto(montoNumber, foto != null)

    val isValid: Boolean
        get() = descripcionRaw == null && montoRaw == null && categoriaRaw == null &&
            fechaRaw == null && notaRaw == null && fotoError == null && !processingPhoto
}

class GastoFormViewModel(
    private val repository: GastoRepository,
    val capturasDir: File,
) : ViewModel() {
    private val _state = MutableStateFlow(GastoFormState())
    val state: StateFlow<GastoFormState> = _state.asStateFlow()

    fun onDescripcion(value: String) = _state.update { it.copy(descripcion = value) }

    fun onMonto(value: String) = _state.update {
        it.copy(monto = value.filter { c -> c.isDigit() || c == '.' || c == ',' })
    }

    fun onNota(value: String) = _state.update { it.copy(nota = value) }
    fun onFecha(value: LocalDate) = _state.update { it.copy(fecha = value) }
    fun touch(field: GastoField) = _state.update { it.copy(touched = it.touched + field) }
    fun messageShown() = _state.update { it.copy(message = null) }

    fun onCategoria(value: String) = _state.update {
        val extra = if (value == GastoRules.OTROS) setOf(GastoField.Nota) else emptySet<GastoField>()
        it.copy(categoria = value, touched = it.touched + GastoField.Categoria + extra)
    }

    fun onFotoCapturada(file: File) {
        _state.update { it.copy(processingPhoto = true) }
        viewModelScope.launch {
            try {
                val compressed = ImageProcessor.compress(file, capturasDir)
                _state.value.foto?.delete()
                _state.update { it.copy(foto = compressed, processingPhoto = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                file.delete()
                _state.update {
                    it.copy(processingPhoto = false, message = "No se pudo procesar la fotografía")
                }
            }
        }
    }

    fun quitarFoto() {
        _state.value.foto?.delete()
        _state.update { it.copy(foto = null) }
    }

    fun guardar() {
        val s = _state.value
        if (!s.isValid || s.saving) return
        val monto = s.montoNumber ?: return
        val categoria = s.categoria ?: return
        val fecha = s.fecha ?: return
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val result = repository.crear(
                descripcion = s.descripcion.trim(),
                monto = monto,
                categoria = categoria,
                fecha = fecha,
                nota = s.nota.trim().ifBlank { null },
                foto = s.foto,
            )
            when (result) {
                is ApiResult.Success -> _state.update { it.copy(saving = false, saved = true) }
                is ApiResult.Error -> _state.update { it.copy(saving = false, message = result.message) }
            }
        }
    }

    override fun onCleared() {
        _state.value.foto?.delete()
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { GastoFormViewModel(container.gastoRepository, container.capturasDir) }
        }
    }
}
