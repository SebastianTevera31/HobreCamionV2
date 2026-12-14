package com.rfz.appflotal.domain.report

import com.rfz.appflotal.data.model.report.ArchivoDescargado
import com.rfz.appflotal.data.model.report.CO2EmissionsReportResponse
import com.rfz.appflotal.data.model.report.FuelConsumptionReportResponse
import com.rfz.appflotal.data.model.report.PeriodoReporte
import com.rfz.appflotal.data.model.report.ReporteMensual
import com.rfz.appflotal.data.repository.report.DescargaReportesMensualesRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DescargarReporteMensualUseCasesTest {

    private class FakeDescargas : DescargaReportesMensualesRepository {
        var nombreRecibido: String? = null

        override suspend fun descargarConsumo(
            meses: List<ReporteMensual<FuelConsumptionReportResponse>>,
            nombreArchivo: String
        ): Result<ArchivoDescargado> {
            nombreRecibido = nombreArchivo
            return Result.success(ArchivoDescargado("content://descargas/1", nombreArchivo, 1))
        }

        override suspend fun descargarEmisiones(
            meses: List<ReporteMensual<CO2EmissionsReportResponse>>,
            nombreArchivo: String
        ): Result<ArchivoDescargado> {
            nombreRecibido = nombreArchivo
            return Result.success(ArchivoDescargado("content://descargas/2", nombreArchivo, 1))
        }
    }

    @Test
    fun nombreArchivoReporteMensual_unMes_usaAnioYMesConDosDigitos() {
        assertEquals("Consumo_2026_01.pdf", nombreArchivoReporteMensual("Consumo", listOf(PeriodoReporte(2026, 1))))
    }

    @Test
    fun nombreArchivoReporteMensual_variosMesesDesordenados_usaDelMasAntiguoAlMasReciente() {
        val periodos = listOf(PeriodoReporte(2026, 11), PeriodoReporte(2025, 12), PeriodoReporte(2026, 1))

        assertEquals("Consumo_2025_12_a_2026_11.pdf", nombreArchivoReporteMensual("Consumo", periodos))
    }

    @Test
    fun descargarConsumo_sinMeses_fallaSinLlamarAlRepositorio(): Unit = runBlocking {
        val repositorio = FakeDescargas()

        val resultado = DescargarReporteConsumoUseCase(repositorio)(emptyList())

        assertTrue(resultado.isFailure)
        assertNull(repositorio.nombreRecibido)
    }

    @Test
    fun descargarEmisiones_dosMeses_mandaElNombreConPrefijoDeEmisiones(): Unit = runBlocking {
        val repositorio = FakeDescargas()
        val meses = listOf(
            ReporteMensual<CO2EmissionsReportResponse>(PeriodoReporte(2026, 11), emptyList()),
            ReporteMensual(PeriodoReporte(2025, 12), emptyList())
        )

        DescargarReporteEmisionesUseCase(repositorio)(meses)

        assertEquals("EmisionesCO2_2025_12_a_2026_11.pdf", repositorio.nombreRecibido)
    }
}
