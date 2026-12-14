package com.rfz.appflotal.domain.report

import com.rfz.appflotal.data.model.report.ArchivoDescargado
import com.rfz.appflotal.data.model.report.CO2EmissionsReportResponse
import com.rfz.appflotal.data.model.report.FuelConsumptionReportResponse
import com.rfz.appflotal.data.model.report.PeriodoReporte
import com.rfz.appflotal.data.model.report.ReporteMensual
import com.rfz.appflotal.data.repository.report.DescargaReportesMensualesRepository
import java.util.Locale
import javax.inject.Inject

/**
 * "Consumo_2026_11.pdf" para un mes y "Consumo_2025_12_a_2026_11.pdf" para varios,
 * con el mes en dos dígitos para que los archivos se ordenen solos en Descargas.
 */
fun nombreArchivoReporteMensual(prefijo: String, periodos: List<PeriodoReporte>): String {
    require(periodos.isNotEmpty()) { "Se necesita al menos un mes" }
    val desde = periodos.min()
    val hasta = periodos.max()
    val rango = if (desde == hasta) desde.comoTexto() else "${desde.comoTexto()}_a_${hasta.comoTexto()}"
    return "${prefijo}_$rango.pdf"
}

private fun PeriodoReporte.comoTexto() = "%04d_%02d".format(Locale.ROOT, anio, mes)

class DescargarReporteConsumoUseCase @Inject constructor(
    private val repository: DescargaReportesMensualesRepository
) {
    suspend operator fun invoke(meses: List<ReporteMensual<FuelConsumptionReportResponse>>): Result<ArchivoDescargado> {
        if (meses.isEmpty()) return Result.failure(IllegalArgumentException("Sin meses para descargar"))
        val nombre = nombreArchivoReporteMensual(PREFIJO_CONSUMO, meses.map { it.periodo })
        return repository.descargarConsumo(meses, nombre)
    }
}

class DescargarReporteEmisionesUseCase @Inject constructor(
    private val repository: DescargaReportesMensualesRepository
) {
    suspend operator fun invoke(meses: List<ReporteMensual<CO2EmissionsReportResponse>>): Result<ArchivoDescargado> {
        if (meses.isEmpty()) return Result.failure(IllegalArgumentException("Sin meses para descargar"))
        val nombre = nombreArchivoReporteMensual(PREFIJO_EMISIONES, meses.map { it.periodo })
        return repository.descargarEmisiones(meses, nombre)
    }
}

const val PREFIJO_CONSUMO = "Consumo"
const val PREFIJO_EMISIONES = "EmisionesCO2"
