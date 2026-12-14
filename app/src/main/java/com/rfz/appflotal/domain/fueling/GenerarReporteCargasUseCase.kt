package com.rfz.appflotal.domain.fueling

import com.rfz.appflotal.data.model.catalog.FuelTypeItem
import com.rfz.appflotal.data.model.fueling.RangoReporte
import com.rfz.appflotal.data.model.fueling.ResultadoReporteCargas
import com.rfz.appflotal.data.repository.fueling.ReporteCargasRepository
import java.text.Normalizer
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

/** Años hacia atrás (incluido el actual) que se pueden consultar. */
const val ANIOS_CONSULTABLES = 5

class RangoReporteInvalidoException : IllegalArgumentException("Periodo fuera del rango permitido")

/**
 * Reglas del periodo del reporte de cargas. El endpoint devuelve todo el historial si no
 * recibe fechas, así que el periodo máximo es un año natural y nunca incluye días futuros.
 */
object PeriodoReporteCargas {

    fun aniosDisponibles(hoy: LocalDate): List<Int> =
        (0 until ANIOS_CONSULTABLES).map { hoy.year - it }

    /** Meses 1..12 que ya empezaron en [anio]. */
    fun mesesDisponibles(anio: Int, hoy: LocalDate): List<Int> = when {
        anio == hoy.year -> (1..hoy.monthValue).toList()
        anio in aniosDisponibles(hoy) -> (1..12).toList()
        else -> emptyList()
    }

    /** [mes] null = el año completo. Devuelve null si el periodo no se puede consultar. */
    fun calcularRango(anio: Int, mes: Int?, hoy: LocalDate): RangoReporte? {
        if (anio !in aniosDisponibles(hoy)) return null
        if (mes != null && mes !in mesesDisponibles(anio, hoy)) return null

        val inicio: LocalDate
        val finDelPeriodo: LocalDate
        if (mes == null) {
            inicio = LocalDate.of(anio, 1, 1)
            finDelPeriodo = LocalDate.of(anio, 12, 31)
        } else {
            val yearMonth = YearMonth.of(anio, mes)
            inicio = yearMonth.atDay(1)
            finDelPeriodo = yearMonth.atEndOfMonth()
        }
        return RangoReporte(inicio = inicio, fin = minOf(finDelPeriodo, hoy))
    }

    /** Ej.: Cargas_2026.pdf, Cargas_2026_03_Diesel.pdf. */
    fun nombreArchivo(anio: Int, mes: Int?, combustible: String?): String = buildString {
        append("Cargas_").append(anio)
        if (mes != null) append('_').append(mes.toString().padStart(2, '0'))
        combustible?.sinCaracteresEspeciales()?.takeIf { it.isNotEmpty() }?.let { append('_').append(it) }
        append(".pdf")
    }

    private fun String.sinCaracteresEspeciales(): String =
        Normalizer.normalize(this, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace(Regex("[^A-Za-z0-9]+"), "")
}

class GenerarReporteCargasUseCase @Inject constructor(
    private val reporteCargasRepository: ReporteCargasRepository
) {
    /** [combustible] null = todos. [hoy] se recibe para poder probar el corte del año en curso. */
    suspend operator fun invoke(
        anio: Int,
        mes: Int?,
        combustible: FuelTypeItem?,
        hoy: LocalDate = LocalDate.now()
    ): Result<ResultadoReporteCargas> {
        val rango = PeriodoReporteCargas.calcularRango(anio, mes, hoy)
            ?: return Result.failure(RangoReporteInvalidoException())
        return reporteCargasRepository.generarHistorialPdf(
            rango = rango,
            combustible = combustible,
            nombreArchivo = PeriodoReporteCargas.nombreArchivo(anio, mes, combustible?.description)
        )
    }
}
