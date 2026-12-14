package com.rfz.appflotal.data.model.fueling

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Test

/** Contrato de api/Vehicle/getFuelingHistoryPDF con una respuesta real del servidor. */
class ReporteCargasModelsTest {

    private fun respuestaReal(): List<FuelingRecordDto> {
        val json = javaClass.classLoader!!.getResource("fueling/getFuelingHistoryPDF.json")!!.readText()
        return Gson().fromJson(json, object : TypeToken<List<FuelingRecordDto>>() {}.type)
    }

    @Test
    fun getFuelingHistoryPdf_respuestaReal_seLeeComoListaDeCargas() {
        val cargas = respuestaReal().map { it.toDomain() }

        assertEquals(18, cargas.size)
        val primera = cargas.first()
        assertEquals("2026-01-03T10:52:47.337", primera.fuelingDate)
        assertEquals("XXX001 - QWERTYUIOP", primera.vehicle)
        assertEquals("40.00 L.", primera.units)
        assertEquals("Diésel(Gasóleo)", primera.fuelType)
        assertEquals("", primera.station) // "N/A" = sin estación
        assertEquals(1154, primera.odometer)
    }

    @Test
    fun resumen_respuestaReal_sumaMontoYCantidadPorUnidad() {
        val resumen = respuestaReal().map { it.toDomain() }.resumen()

        assertEquals(18, resumen.totalCargas)
        assertEquals(4355.0, resumen.montoTotal, 0.001)
        assertEquals(mapOf("L." to 981.0, "Gal." to 12.0), resumen.cantidadPorUnidad)
    }

    @Test
    fun resumen_valoresIlegibles_noSuman() {
        val carga = FuelingRecordDto(units = "", amount = "N/A").toDomain()
        val resumen = listOf(carga).resumen()

        assertEquals(1, resumen.totalCargas)
        assertEquals(0.0, resumen.montoTotal, 0.0)
        assertEquals(emptyMap<String, Double>(), resumen.cantidadPorUnidad)
    }
}
