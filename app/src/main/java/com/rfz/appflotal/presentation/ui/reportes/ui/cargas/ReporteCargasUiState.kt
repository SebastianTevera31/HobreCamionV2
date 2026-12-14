package com.rfz.appflotal.presentation.ui.reportes.ui.cargas

import com.rfz.appflotal.data.model.catalog.FuelTypeItem
import com.rfz.appflotal.data.model.fueling.RangoReporte
import com.rfz.appflotal.data.model.fueling.ReporteCargasPdf
import java.time.LocalTime

data class ReporteCargasUiState(
    val anios: List<Int> = emptyList(),
    val anioSeleccionado: Int = 0,
    val meses: List<Int> = emptyList(),
    // null = todo el año.
    val mesSeleccionado: Int? = null,
    val combustibles: List<FuelTypeItem> = emptyList(),
    val combustiblesCargando: Boolean = true,
    val combustiblesFallaron: Boolean = false,
    // null = todos los combustibles.
    val combustibleSeleccionadoId: Int? = null,
    val rango: RangoReporte? = null,
    val estado: EstadoReporteCargas = EstadoReporteCargas.Inactivo,
    val sinConexion: Boolean = false,
) {
    val puedeGenerar: Boolean
        get() = rango != null && !sinConexion && estado != EstadoReporteCargas.Generando
}

sealed interface EstadoReporteCargas {
    data object Inactivo : EstadoReporteCargas
    data object Generando : EstadoReporteCargas
    data class Listo(val reporte: ReporteCargasPdf, val generadoA: LocalTime) : EstadoReporteCargas
    data object SinRegistros : EstadoReporteCargas
}

enum class ErrorReporteCargas { SinConexion, Servidor, PeriodoInvalido }

sealed interface EfectoReporteCargas {
    data class MostrarError(val error: ErrorReporteCargas) : EfectoReporteCargas
}
