package com.rfz.appflotal.data.local.reportes

import android.content.Context
import com.rfz.appflotal.R
import com.rfz.appflotal.core.util.Commons
import com.rfz.appflotal.data.model.report.CO2EmissionsReportResponse
import com.rfz.appflotal.data.model.report.FuelConsumptionReportResponse
import com.rfz.appflotal.data.model.report.ReporteMensual
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.OutputStream
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/** Arma los PDFs de Consumo de combustible y Emisiones de CO2: una fila por mes y combustible. */
class GeneradorPdfReportesMensuales @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dibujante: DibujantePdfTabla
) {
    private val formatoFechaHora get() = DateTimeFormatter.ofPattern("${Commons.displayDatePattern()} HH:mm")

    fun escribirConsumo(
        meses: List<ReporteMensual<FuelConsumptionReportResponse>>,
        datosAl: Long?,
        salida: OutputStream
    ) {
        val columnas = listOf(
            ColumnaPdf(texto(R.string.mes), 130f),
            ColumnaPdf(texto(R.string.tipo_combustible), 170f),
            ColumnaPdf(texto(R.string.odometro_mensual), 110f, alDerecha = true),
            ColumnaPdf(texto(R.string.combustible_mensual), 130f, alDerecha = true),
            ColumnaPdf(texto(R.string.numero_cargas), 100f, alDerecha = true),
            ColumnaPdf(texto(R.string.rendimiento_mensual), 142f, alDerecha = true)
        )
        val filas = meses.flatMap { mes ->
            mes.registros.map {
                listOf(
                    mes.periodo.nombre(),
                    it.fuelTypeName.oSinDato(),
                    it.monthlyOdometer.oSinDato(),
                    it.monthlyFuel.oSinDato(),
                    it.loadCount.toString(),
                    it.monthlyPerformance.oSinDato()
                )
            }
        }
        val cargas = meses.sumOf { mes -> mes.registros.sumOf { it.loadCount } }
        val contenido = ContenidoPdfTabla(
            titulo = texto(R.string.reporte_mensual_pdf_titulo_consumo),
            datosIzquierda = encabezado(meses, datosAl),
            datosDerecha = listOf(
                DatoPdf(texto(R.string.reporte_mensual_pdf_meses), meses.size.toString()),
                DatoPdf(texto(R.string.reporte_cargas_pdf_total_cargas), cargas.toString())
            ),
            columnas = columnas,
            filas = filas
        )
        dibujante.escribir(contenido, salida)
    }

    fun escribirEmisiones(
        meses: List<ReporteMensual<CO2EmissionsReportResponse>>,
        datosAl: Long?,
        salida: OutputStream
    ) {
        val columnas = listOf(
            ColumnaPdf(texto(R.string.mes), 180f),
            ColumnaPdf(texto(R.string.tipo_combustible), 222f),
            ColumnaPdf(texto(R.string.odometro_mensual), 180f, alDerecha = true),
            ColumnaPdf(texto(R.string.emisiones_mensuales), 200f, alDerecha = true)
        )
        val filas = meses.flatMap { mes ->
            mes.registros.map {
                listOf(
                    mes.periodo.nombre(),
                    it.fuelTypeName.oSinDato(),
                    it.monthlyOdometer.oSinDato(),
                    it.monthlyCO2Emissions.oSinDato()
                )
            }
        }
        val contenido = ContenidoPdfTabla(
            titulo = texto(R.string.reporte_mensual_pdf_titulo_emisiones),
            datosIzquierda = encabezado(meses, datosAl),
            datosDerecha = listOf(DatoPdf(texto(R.string.reporte_mensual_pdf_meses), meses.size.toString())),
            columnas = columnas,
            filas = filas
        )
        dibujante.escribir(contenido, salida)
    }

    /** Periodo, fecha de generación y, si se conoce, de cuándo son los datos (pueden venir del caché). */
    private fun encabezado(meses: List<ReporteMensual<*>>, datosAl: Long?): List<DatoPdf> {
        val masReciente = meses.maxOf { it.periodo }
        val masAntiguo = meses.minOf { it.periodo }
        val periodo = if (masReciente == masAntiguo) {
            masReciente.nombre()
        } else {
            "${masAntiguo.nombre()} – ${masReciente.nombre()}"
        }
        return listOfNotNull(
            DatoPdf(texto(R.string.reporte_cargas_periodo), periodo),
            DatoPdf(texto(R.string.reporte_cargas_pdf_generado), LocalDateTime.now().format(formatoFechaHora)),
            datosAl?.let { DatoPdf(texto(R.string.reporte_mensual_pdf_datos_al), fechaHora(it)) }
        )
    }

    private fun fechaHora(milis: Long): String =
        Instant.ofEpochMilli(milis).atZone(ZoneId.systemDefault()).format(formatoFechaHora)

    private fun String.oSinDato() = ifBlank { SIN_DATO_PDF }

    private fun texto(id: Int) = context.getString(id)
}
