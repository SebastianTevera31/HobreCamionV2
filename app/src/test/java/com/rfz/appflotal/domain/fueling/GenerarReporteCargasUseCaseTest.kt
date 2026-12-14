package com.rfz.appflotal.domain.fueling

import com.rfz.appflotal.data.model.catalog.FuelTypeItem
import com.rfz.appflotal.data.model.fueling.RangoReporte
import com.rfz.appflotal.data.model.fueling.ResultadoReporteCargas
import com.rfz.appflotal.data.repository.fueling.ReporteCargasRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

private class FakeReporteCargas : ReporteCargasRepository {
    var rango: RangoReporte? = null
    var tipoCombustibleId: Int? = null
    var nombreArchivo: String? = null
    var llamadas = 0

    override suspend fun generarHistorialPdf(
        rango: RangoReporte,
        combustible: FuelTypeItem?,
        nombreArchivo: String
    ): Result<ResultadoReporteCargas> {
        llamadas++
        this.rango = rango
        this.tipoCombustibleId = combustible?.id
        this.nombreArchivo = nombreArchivo
        return Result.success(ResultadoReporteCargas.SinRegistros)
    }
}

class GenerarReporteCargasUseCaseTest {

    private val hoy = LocalDate.of(2026, 12, 9)
    private val repositorio = FakeReporteCargas()
    private val generar = GenerarReporteCargasUseCase(repositorio)

    @Test
    fun invoke_anioAnteriorSinMes_pideElAnioCompleto() = runBlocking {
        generar(anio = 2025, mes = null, combustible = null, hoy = hoy)

        assertEquals(RangoReporte(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31)), repositorio.rango)
        assertNull(repositorio.tipoCombustibleId)
        assertEquals("Cargas_2025.pdf", repositorio.nombreArchivo)
    }

    @Test
    fun invoke_anioActualSinMes_terminaHoy() = runBlocking {
        generar(anio = 2026, mes = null, combustible = null, hoy = hoy)

        assertEquals(RangoReporte(LocalDate.of(2026, 1, 1), hoy), repositorio.rango)
    }

    @Test
    fun invoke_mesCompletoConCombustible_pideElMesYEnviaElTipo() = runBlocking {
        generar(anio = 2024, mes = 2, combustible = FuelTypeItem(3, "Diésel"), hoy = hoy)

        assertEquals(RangoReporte(LocalDate.of(2024, 2, 1), LocalDate.of(2024, 2, 29)), repositorio.rango)
        assertEquals(3, repositorio.tipoCombustibleId)
        assertEquals("Cargas_2024_02_Diesel.pdf", repositorio.nombreArchivo)
    }

    @Test
    fun invoke_mesEnCurso_terminaHoy() = runBlocking {
        generar(anio = 2026, mes = 12, combustible = null, hoy = hoy)

        assertEquals(RangoReporte(LocalDate.of(2026, 12, 1), hoy), repositorio.rango)
    }

    @Test
    fun invoke_anioFuturo_fallaSinConsultarAlServidor() = runBlocking {
        val resultado = generar(anio = 2027, mes = null, combustible = null, hoy = hoy)

        assertTrue(resultado.exceptionOrNull() is RangoReporteInvalidoException)
        assertEquals(0, repositorio.llamadas)
    }

    @Test
    fun invoke_mesFuturoDelAnioActual_fallaSinConsultarAlServidor() = runBlocking {
        val resultado = generar(anio = 2026, mes = 1, combustible = null, hoy = LocalDate.of(2026, 1, 1))
        assertTrue(resultado.isSuccess)

        val futuro = generar(anio = 2026, mes = 2, combustible = null, hoy = LocalDate.of(2026, 1, 31))
        assertTrue(futuro.exceptionOrNull() is RangoReporteInvalidoException)
        assertEquals(1, repositorio.llamadas)
    }

    @Test
    fun invoke_anioFueraDeLaVentana_falla() = runBlocking {
        val resultado = generar(anio = 2026 - ANIOS_CONSULTABLES, mes = null, combustible = null, hoy = hoy)

        assertTrue(resultado.exceptionOrNull() is RangoReporteInvalidoException)
    }

    @Test
    fun mesesDisponibles_anioActual_soloHastaElMesEnCurso() {
        assertEquals((1..12).toList(), PeriodoReporteCargas.mesesDisponibles(2026, hoy))
        assertEquals(listOf(1, 2, 3), PeriodoReporteCargas.mesesDisponibles(2026, LocalDate.of(2026, 3, 15)))
        assertEquals((1..12).toList(), PeriodoReporteCargas.mesesDisponibles(2025, LocalDate.of(2026, 3, 15)))
    }
}
