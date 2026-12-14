package com.rfz.appflotal.presentation.ui.reportes.ui.cargas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rfz.appflotal.data.NetworkStatus
import com.rfz.appflotal.data.model.fueling.ResultadoReporteCargas
import com.rfz.appflotal.data.network.service.DataError
import com.rfz.appflotal.domain.fueling.GenerarReporteCargasUseCase
import com.rfz.appflotal.domain.fueling.GetFuelTypesUseCase
import com.rfz.appflotal.domain.fueling.PeriodoReporteCargas
import com.rfz.appflotal.domain.fueling.RangoReporteInvalidoException
import com.rfz.appflotal.domain.wifi.WifiUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

@HiltViewModel
class ReporteCargasViewModel @Inject constructor(
    private val getFuelTypesUseCase: GetFuelTypesUseCase,
    private val generarReporteCargasUseCase: GenerarReporteCargasUseCase,
    wifiUseCase: WifiUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(estadoInicial(LocalDate.now()))
    val uiState: StateFlow<ReporteCargasUiState> = _uiState.asStateFlow()

    private val _efectos = Channel<EfectoReporteCargas>(Channel.BUFFERED)
    val efectos: Flow<EfectoReporteCargas> = _efectos.receiveAsFlow()

    init {
        cargarCombustibles()
        viewModelScope.launch {
            wifiUseCase().collect { red ->
                _uiState.update { it.copy(sinConexion = red != NetworkStatus.Connected) }
            }
        }
    }

    fun cargarCombustibles() {
        viewModelScope.launch {
            _uiState.update { it.copy(combustiblesCargando = true, combustiblesFallaron = false) }
            getFuelTypesUseCase()
                .onSuccess { tipos ->
                    _uiState.update { it.copy(combustibles = tipos, combustiblesCargando = false) }
                }
                .onFailure {
                    _uiState.update { it.copy(combustiblesCargando = false, combustiblesFallaron = true) }
                }
        }
    }

    fun seleccionarAnio(anio: Int) {
        val hoy = LocalDate.now()
        val meses = PeriodoReporteCargas.mesesDisponibles(anio, hoy)
        _uiState.update { estado ->
            // Si el mes elegido aún no ocurre en el nuevo año, se vuelve a "todo el año".
            val mes = estado.mesSeleccionado?.takeIf { it in meses }
            estado.copy(
                anioSeleccionado = anio,
                meses = meses,
                mesSeleccionado = mes,
                rango = PeriodoReporteCargas.calcularRango(anio, mes, hoy)
            ).sinResultado()
        }
    }

    fun seleccionarMes(mes: Int?) {
        _uiState.update { estado ->
            estado.copy(
                mesSeleccionado = mes,
                rango = PeriodoReporteCargas.calcularRango(estado.anioSeleccionado, mes, LocalDate.now())
            ).sinResultado()
        }
    }

    fun seleccionarCombustible(id: Int?) {
        _uiState.update { it.copy(combustibleSeleccionadoId = id).sinResultado() }
    }

    fun generar() {
        val estado = _uiState.value
        if (!estado.puedeGenerar) return
        _uiState.update { it.copy(estado = EstadoReporteCargas.Generando) }

        viewModelScope.launch {
            val combustible = estado.combustibles.firstOrNull { it.id == estado.combustibleSeleccionadoId }
            generarReporteCargasUseCase(estado.anioSeleccionado, estado.mesSeleccionado, combustible)
                .onSuccess { resultado ->
                    val nuevoEstado = when (resultado) {
                        is ResultadoReporteCargas.Generado ->
                            EstadoReporteCargas.Listo(resultado.reporte, LocalTime.now())
                        ResultadoReporteCargas.SinRegistros -> EstadoReporteCargas.SinRegistros
                    }
                    _uiState.update { it.copy(estado = nuevoEstado) }
                }
                .onFailure { error ->
                    _uiState.update { it.copy(estado = EstadoReporteCargas.Inactivo) }
                    _efectos.send(EfectoReporteCargas.MostrarError(error.aErrorReporte()))
                }
        }
    }

    /** Un PDF de otro periodo ya no corresponde a los filtros en pantalla. */
    private fun ReporteCargasUiState.sinResultado(): ReporteCargasUiState =
        if (estado == EstadoReporteCargas.Generando) this else copy(estado = EstadoReporteCargas.Inactivo)

    private fun Throwable.aErrorReporte(): ErrorReporteCargas = when (this) {
        is DataError.Network -> ErrorReporteCargas.SinConexion
        is RangoReporteInvalidoException -> ErrorReporteCargas.PeriodoInvalido
        else -> ErrorReporteCargas.Servidor
    }

    private companion object {
        fun estadoInicial(hoy: LocalDate): ReporteCargasUiState {
            val anio = hoy.year
            return ReporteCargasUiState(
                anios = PeriodoReporteCargas.aniosDisponibles(hoy),
                anioSeleccionado = anio,
                meses = PeriodoReporteCargas.mesesDisponibles(anio, hoy),
                rango = PeriodoReporteCargas.calcularRango(anio, null, hoy)
            )
        }
    }
}
