package com.rfz.appflotal.presentation.ui.reportes.ui.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rfz.appflotal.data.NetworkStatus
import com.rfz.appflotal.data.model.report.ArchivoDescargado
import com.rfz.appflotal.data.model.report.ReporteMensual
import com.rfz.appflotal.data.model.report.agruparPorPeriodo
import com.rfz.appflotal.domain.wifi.WifiUseCase
import com.rfz.appflotal.presentation.ui.utils.LoadState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Lógica común de Consumo de combustible y Emisiones de CO2. Las operaciones llegan como
 * funciones para que la clase base no llame miembros de la hija antes de que existan.
 */
abstract class ReporteMensualViewModel<T>(
    private val obtener: suspend () -> Result<List<T>>,
    private val mesDe: (T) -> String,
    private val descargarMeses: suspend (List<ReporteMensual<T>>) -> Result<ArchivoDescargado>,
    wifiUseCase: WifiUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReporteMensualUiState<T>())
    val uiState: StateFlow<ReporteMensualUiState<T>> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            wifiUseCase().collect { status ->
                _uiState.update { it.copy(isOffline = status != NetworkStatus.Connected) }
            }
        }
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(loadState = LoadState.Loading) }
            obtener().fold(
                onSuccess = { reportes -> _uiState.update { it.conMeses(reportes.agruparPorPeriodo(mesDe)) } },
                onFailure = { error -> _uiState.update { it.copy(loadState = LoadState.Error(error.toString())) } }
            )
        }
    }

    fun seleccionarPeriodo(indice: Int) {
        _uiState.update { it.seleccionar(indice) }
    }

    fun abrirDescarga() {
        _uiState.update {
            if (it.puedeDescargar) it.copy(descarga = EstadoDescarga.Eligiendo(AlcanceDescarga.MesSeleccionado)) else it
        }
    }

    fun cerrarDescarga() {
        _uiState.update { it.copy(descarga = EstadoDescarga.Cerrada) }
    }

    fun elegirAlcance(alcance: AlcanceDescarga) {
        _uiState.update { estado ->
            if (estado.descarga is EstadoDescarga.Eligiendo) estado.copy(descarga = EstadoDescarga.Eligiendo(alcance)) else estado
        }
    }

    fun descargar() {
        val eligiendo = _uiState.value.descarga as? EstadoDescarga.Eligiendo ?: return
        val alcance = eligiendo.alcance
        val meses = _uiState.value.mesesADescargar(alcance)
        _uiState.update { it.copy(descarga = EstadoDescarga.Generando(alcance)) }

        viewModelScope.launch {
            val resultado = descargarMeses(meses)
            _uiState.update { estado ->
                // Si el usuario cerró la hoja mientras se generaba, el archivo queda guardado y no se reabre.
                if (estado.descarga !is EstadoDescarga.Generando) return@update estado
                val siguiente = resultado.fold(
                    onSuccess = { EstadoDescarga.Lista(it) },
                    onFailure = { EstadoDescarga.Eligiendo(alcance, fallo = true) }
                )
                estado.copy(descarga = siguiente)
            }
        }
    }
}
