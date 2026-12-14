package com.rfz.appflotal.data.repository.report

import android.util.Log
import com.rfz.appflotal.data.local.reportes.AlmacenDescargas
import com.rfz.appflotal.data.local.reportes.GeneradorPdfReportesMensuales
import com.rfz.appflotal.data.model.report.ArchivoDescargado
import com.rfz.appflotal.data.model.report.CO2EmissionsReportResponse
import com.rfz.appflotal.data.model.report.FuelConsumptionReportResponse
import com.rfz.appflotal.data.model.report.ReporteMensual
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

/** Genera los PDFs de los reportes mensuales con datos ya cargados y los guarda en Descargas. */
interface DescargaReportesMensualesRepository {
    suspend fun descargarConsumo(
        meses: List<ReporteMensual<FuelConsumptionReportResponse>>,
        nombreArchivo: String
    ): Result<ArchivoDescargado>

    suspend fun descargarEmisiones(
        meses: List<ReporteMensual<CO2EmissionsReportResponse>>,
        nombreArchivo: String
    ): Result<ArchivoDescargado>
}

class DescargaReportesMensualesRepositoryImpl @Inject constructor(
    private val generador: GeneradorPdfReportesMensuales,
    private val almacen: AlmacenDescargas,
    private val cache: ReportLocalCache
) : DescargaReportesMensualesRepository {

    override suspend fun descargarConsumo(
        meses: List<ReporteMensual<FuelConsumptionReportResponse>>,
        nombreArchivo: String
    ): Result<ArchivoDescargado> = guardar(nombreArchivo) {
        val datosAl = cache.getFuelReportSavedAt()
        almacen.guardarPdf(nombreArchivo) { generador.escribirConsumo(meses, datosAl, it) }
    }

    override suspend fun descargarEmisiones(
        meses: List<ReporteMensual<CO2EmissionsReportResponse>>,
        nombreArchivo: String
    ): Result<ArchivoDescargado> = guardar(nombreArchivo) {
        val datosAl = cache.getCO2ReportSavedAt()
        almacen.guardarPdf(nombreArchivo) { generador.escribirEmisiones(meses, datosAl, it) }
    }

    private suspend fun guardar(
        nombreArchivo: String,
        accion: suspend () -> ArchivoDescargado
    ): Result<ArchivoDescargado> = try {
        Result.success(accion())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "No se pudo guardar $nombreArchivo", e)
        Result.failure(e)
    }

    private companion object {
        const val TAG = "DescargaReportesMensuales"
    }
}
