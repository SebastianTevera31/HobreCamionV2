package com.rfz.appflotal.data.model.report

import java.text.Normalizer
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/** Mes de un reporte mensual; se ordena por año y luego por mes. */
data class PeriodoReporte(val anio: Int, val mes: Int) : Comparable<PeriodoReporte> {

    override fun compareTo(other: PeriodoReporte): Int =
        compareValuesBy(this, other, { it.anio }, { it.mes })

    /** "Noviembre" en el idioma del teléfono. */
    fun nombreMes(locale: Locale = Locale.getDefault()): String =
        Month.of(mes).getDisplayName(TextStyle.FULL_STANDALONE, locale)
            .replaceFirstChar { it.titlecase(locale) }

    /** "Nov"; algunos idiomas abrevian con punto ("nov.") y se quita para que todas midan parecido. */
    fun nombreMesCorto(locale: Locale = Locale.getDefault()): String =
        Month.of(mes).getDisplayName(TextStyle.SHORT_STANDALONE, locale)
            .removeSuffix(".")
            .replaceFirstChar { it.titlecase(locale) }

    /** "Noviembre 2026". */
    fun nombre(locale: Locale = Locale.getDefault()): String = "${nombreMes(locale)} $anio"

    companion object {
        /** Lee el campo "mes" del API, por ejemplo "2025 / Diciembre" o "2025 / December". */
        fun desdeApi(texto: String): PeriodoReporte? {
            val anio = REGEX_ANIO.find(texto)?.value?.toIntOrNull() ?: return null
            val palabras = REGEX_PALABRA.findAll(texto.normalizar()).map { it.value }.toList()
            val indice = NOMBRES_MES_API.indexOfFirst { nombres -> palabras.any { it in nombres } }
            if (indice < 0) return null
            return PeriodoReporte(anio = anio, mes = indice + 1)
        }
    }
}

/** Registros de un mismo mes; puede haber varios cuando hubo más de un tipo de combustible. */
data class ReporteMensual<T>(val periodo: PeriodoReporte, val registros: List<T>)

/** Agrupa por mes, del más reciente al más antiguo; descarta los meses que no se pueden leer. */
fun <T> List<T>.agruparPorPeriodo(mesDe: (T) -> String): List<ReporteMensual<T>> =
    mapNotNull { registro -> PeriodoReporte.desdeApi(mesDe(registro))?.let { it to registro } }
        .groupBy(keySelector = { it.first }, valueTransform = { it.second })
        .map { (periodo, registros) -> ReporteMensual(periodo, registros) }
        .sortedByDescending { it.periodo }

// El API escribe el mes según el idioma del usuario; estos nombres no se traducen.
private val NOMBRES_MES_API = listOf(
    listOf("enero", "january"),
    listOf("febrero", "february"),
    listOf("marzo", "march"),
    listOf("abril", "april"),
    listOf("mayo", "may"),
    listOf("junio", "june"),
    listOf("julio", "july"),
    listOf("agosto", "august"),
    listOf("septiembre", "setiembre", "september"),
    listOf("octubre", "october"),
    listOf("noviembre", "november"),
    listOf("diciembre", "december")
)

private val REGEX_ANIO = Regex("""\b\d{4}\b""")
private val REGEX_PALABRA = Regex("""\p{L}+""")
private val REGEX_ACENTO = Regex("""\p{Mn}+""")

private fun String.normalizar(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(REGEX_ACENTO, "").lowercase(Locale.ROOT)
