package com.rfz.appflotal.data.repository.fueling

import android.util.Log
import com.rfz.appflotal.data.local.reportes.AlmacenReportesPdf
import com.rfz.appflotal.data.local.reportes.GeneradorPdfCargas
import com.rfz.appflotal.data.model.catalog.FuelTypeItem
import com.rfz.appflotal.data.model.fueling.EncabezadoReporteCargas
import com.rfz.appflotal.data.model.fueling.RangoReporte
import com.rfz.appflotal.data.model.fueling.ResultadoReporteCargas
import com.rfz.appflotal.data.model.fueling.toDomain
import com.rfz.appflotal.data.network.service.fueling.RemoteFuelingDataSource
import com.rfz.appflotal.domain.database.GetTasksUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

private const val TAG = "ReporteCargasRepository"

/** Mismo formato que usa el filtro del historial de cargas (getFuelingHistory). */
private val FORMATO_FECHA_SERVIDOR: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
private val FIN_DEL_DIA: LocalTime = LocalTime.of(23, 59, 59)

interface ReporteCargasRepository {
    /** [combustible] null = todos los combustibles. */
    suspend fun generarHistorialPdf(
        rango: RangoReporte,
        combustible: FuelTypeItem?,
        nombreArchivo: String
    ): Result<ResultadoReporteCargas>
}

class ReporteCargasRepositoryImpl @Inject constructor(
    private val remoteFuelingDataSource: RemoteFuelingDataSource,
    private val generadorPdfCargas: GeneradorPdfCargas,
    private val almacenReportesPdf: AlmacenReportesPdf,
    private val getTasksUseCase: GetTasksUseCase
) : ReporteCargasRepository {

    private suspend fun token(): String? =
        getTasksUseCase().first().firstOrNull()?.fld_token?.takeIf { it.isNotBlank() }

    override suspend fun generarHistorialPdf(
        rango: RangoReporte,
        combustible: FuelTypeItem?,
        nombreArchivo: String
    ): Result<ResultadoReporteCargas> {
        val token = token() ?: return Result.failure(Exception("No hay usuario logueado"))
        val cargas = remoteFuelingDataSource.getCargasParaReporte(
            token = token,
            fechaInicio = rango.inicio.atStartOfDay().format(FORMATO_FECHA_SERVIDOR),
            fechaFin = rango.fin.atTime(FIN_DEL_DIA).format(FORMATO_FECHA_SERVIDOR),
            tipoCombustible = combustible?.id
        ).getOrElse { return Result.failure(it) }
            .map { it.toDomain() }

        if (cargas.isEmpty()) return Result.success(ResultadoReporteCargas.SinRegistros)

        val encabezado = EncabezadoReporteCargas(rango = rango, combustible = combustible?.description)
        return try {
            val reporte = almacenReportesPdf.guardar(nombreArchivo) { salida ->
                generadorPdfCargas.escribir(cargas, encabezado, salida)
            }
            Result.success(ResultadoReporteCargas.Generado(reporte))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "No se pudo armar el PDF de cargas", e)
            Result.failure(e)
        }
    }
}
