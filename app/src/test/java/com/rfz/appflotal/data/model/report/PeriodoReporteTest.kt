package com.rfz.appflotal.data.model.report

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PeriodoReporteTest {

    @Test
    fun desdeApi_mesEnEspanol_leeAnioYMes() {
        assertEquals(PeriodoReporte(2025, 12), PeriodoReporte.desdeApi("2025 / Diciembre"))
    }

    @Test
    fun desdeApi_mesEnIngles_leeAnioYMes() {
        assertEquals(PeriodoReporte(2026, 11), PeriodoReporte.desdeApi("2026 / November"))
    }

    @Test
    fun desdeApi_sinAnioOMesReconocible_devuelveNull() {
        assertNull(PeriodoReporte.desdeApi("Diciembre"))
        assertNull(PeriodoReporte.desdeApi("2025 / Mes13"))
    }

    @Test
    fun agruparPorPeriodo_mesesDesordenados_ordenaDelMasRecienteAlMasAntiguo() {
        val meses = listOf("2026 / Enero", "2025 / Diciembre", "2026 / Noviembre")
            .agruparPorPeriodo { it }
            .map { it.periodo }

        assertEquals(
            listOf(PeriodoReporte(2026, 11), PeriodoReporte(2026, 1), PeriodoReporte(2025, 12)),
            meses
        )
    }

    @Test
    fun agruparPorPeriodo_mismoMesConVariosCombustibles_juntaLosRegistros() {
        val registros = listOf("2026 / Noviembre" to "Diésel", "2026 / Noviembre" to "Gasolina")

        val meses = registros.agruparPorPeriodo { it.first }

        assertEquals(1, meses.size)
        assertEquals(listOf("Diésel", "Gasolina"), meses.single().registros.map { it.second })
    }

    @Test
    fun agruparPorPeriodo_mesIlegible_loDescarta() {
        val meses = listOf("2026 / Noviembre", "sin fecha").agruparPorPeriodo { it }

        assertEquals(listOf(PeriodoReporte(2026, 11)), meses.map { it.periodo })
    }
}
