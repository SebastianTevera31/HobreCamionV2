package com.rfz.appflotal.data.model.fueling

import java.time.LocalDate

/** Periodo del reporte; ambos extremos son inclusivos. */
data class RangoReporte(
    val inicio: LocalDate,
    val fin: LocalDate
)

/** PDF ya guardado en la caché de la app; la UI lo abre o comparte por su [ruta]. */
data class ReporteCargasPdf(
    val ruta: String,
    val nombre: String,
    val tamanoBytes: Long
)

sealed interface ResultadoReporteCargas {
    data class Generado(val reporte: ReporteCargasPdf) : ResultadoReporteCargas
    data object SinRegistros : ResultadoReporteCargas
}

/** Datos del encabezado del PDF. [combustible] null = todos. */
data class EncabezadoReporteCargas(
    val rango: RangoReporte,
    val combustible: String?
)

/** [cantidadPorUnidad] separa litros y galones, p. ej. {"L." = 981.0, "Gal." = 12.0}. */
data class ResumenReporteCargas(
    val totalCargas: Int,
    val montoTotal: Double,
    val cantidadPorUnidad: Map<String, Double>
)

/**
 * El servidor manda [FuelingRecord.amount] ("$1,600.00") y [FuelingRecord.units] ("40.00 L.")
 * ya formateados; un valor que no se pueda leer no suma.
 */
fun List<FuelingRecord>.resumen(): ResumenReporteCargas {
    val cantidades = linkedMapOf<String, Double>()
    forEach { carga ->
        val partes = carga.units.trim().split(Regex("\\s+"), limit = 2)
        val cantidad = partes.firstOrNull()?.aNumero() ?: return@forEach
        val unidad = partes.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return@forEach
        cantidades[unidad] = (cantidades[unidad] ?: 0.0) + cantidad
    }
    return ResumenReporteCargas(
        totalCargas = size,
        montoTotal = sumOf { it.amount.aNumero() ?: 0.0 },
        cantidadPorUnidad = cantidades
    )
}

private fun String.aNumero(): Double? = replace(Regex("[^0-9.\\-]"), "").toDoubleOrNull()
