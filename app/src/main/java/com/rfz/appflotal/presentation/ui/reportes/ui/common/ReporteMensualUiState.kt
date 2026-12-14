package com.rfz.appflotal.presentation.ui.reportes.ui.common

import com.rfz.appflotal.data.model.report.ArchivoDescargado
import com.rfz.appflotal.data.model.report.PeriodoReporte
import com.rfz.appflotal.data.model.report.ReporteMensual
import com.rfz.appflotal.presentation.ui.utils.LoadState

/** Estado de los reportes que se consultan por mes (Consumo de combustible y Emisiones de CO2). */
data class ReporteMensualUiState<T>(
    val meses: List<ReporteMensual<T>> = emptyList(),
    val indiceSeleccionado: Int = 0,
    val loadState: LoadState<Unit> = LoadState.Loading,
    val isOffline: Boolean = false,
    val descarga: EstadoDescarga = EstadoDescarga.Cerrada
) {
    val periodos: List<PeriodoReporte> get() = meses.map { it.periodo }
    val registrosSeleccionados: List<T> get() = meses.getOrNull(indiceSeleccionado)?.registros.orEmpty()
    val puedeDescargar: Boolean get() = meses.isNotEmpty() && loadState !is LoadState.Error
}

enum class AlcanceDescarga { MesSeleccionado, TodosLosMeses }

/** Estados de la hoja de descarga; [Cerrada] significa que la hoja no se muestra. */
sealed interface EstadoDescarga {
    data object Cerrada : EstadoDescarga
    data class Eligiendo(val alcance: AlcanceDescarga, val fallo: Boolean = false) : EstadoDescarga
    data class Generando(val alcance: AlcanceDescarga) : EstadoDescarga
    data class Lista(val archivo: ArchivoDescargado) : EstadoDescarga
}

/** Al recargar se conserva el mes que estaba viendo; si ya no existe, se va al más reciente. */
fun <T> ReporteMensualUiState<T>.conMeses(nuevos: List<ReporteMensual<T>>): ReporteMensualUiState<T> {
    val anterior = meses.getOrNull(indiceSeleccionado)?.periodo
    val indice = nuevos.indexOfFirst { it.periodo == anterior }.coerceAtLeast(0)
    return copy(meses = nuevos, indiceSeleccionado = indice, loadState = LoadState.Success(Unit))
}

fun <T> ReporteMensualUiState<T>.seleccionar(indice: Int): ReporteMensualUiState<T> =
    if (indice in meses.indices) copy(indiceSeleccionado = indice) else this

/** Meses que entran en el PDF según lo que eligió el usuario. */
fun <T> ReporteMensualUiState<T>.mesesADescargar(alcance: AlcanceDescarga): List<ReporteMensual<T>> =
    when (alcance) {
        AlcanceDescarga.MesSeleccionado -> listOfNotNull(meses.getOrNull(indiceSeleccionado))
        AlcanceDescarga.TodosLosMeses -> meses
    }
