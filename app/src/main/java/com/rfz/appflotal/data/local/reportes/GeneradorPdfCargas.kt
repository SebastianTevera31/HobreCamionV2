package com.rfz.appflotal.data.local.reportes

import android.content.Context
import com.rfz.appflotal.R
import com.rfz.appflotal.core.util.Commons
import com.rfz.appflotal.data.model.fueling.EncabezadoReporteCargas
import com.rfz.appflotal.data.model.fueling.FuelingRecord
import com.rfz.appflotal.data.model.fueling.resumen
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.OutputStream
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

/** Arma el PDF del historial de cargas; quién y dónde se guarda lo decide [AlmacenReportesPdf]. */
class GeneradorPdfCargas @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dibujante: DibujantePdfTabla
) {
    private val formatoFecha get() = DateTimeFormatter.ofPattern(Commons.displayDatePattern())
    private val formatoFechaHora get() = DateTimeFormatter.ofPattern("${Commons.displayDatePattern()} HH:mm")

    fun escribir(cargas: List<FuelingRecord>, encabezado: EncabezadoReporteCargas, salida: OutputStream) {
        val resumen = cargas.resumen()
        val periodo = "${encabezado.rango.inicio.format(formatoFecha)} – ${encabezado.rango.fin.format(formatoFecha)}"
        val cantidad = resumen.cantidadPorUnidad.entries
            .joinToString(" · ") { (unidad, total) -> "%,.2f %s".format(Locale.US, total, unidad) }
            .ifEmpty { SIN_DATO_PDF }

        val contenido = ContenidoPdfTabla(
            titulo = texto(R.string.reporte_cargas_pdf_titulo),
            datosIzquierda = listOf(
                DatoPdf(texto(R.string.reporte_cargas_periodo), periodo),
                DatoPdf(texto(R.string.reporte_cargas_combustible), encabezado.combustible ?: texto(R.string.todos)),
                DatoPdf(texto(R.string.reporte_cargas_pdf_generado), LocalDateTime.now().format(formatoFechaHora))
            ),
            datosDerecha = listOf(
                DatoPdf(texto(R.string.reporte_cargas_pdf_total_cargas), resumen.totalCargas.toString()),
                DatoPdf(texto(R.string.reporte_cargas_pdf_monto_total), "$%,.2f".format(Locale.US, resumen.montoTotal)),
                DatoPdf(texto(R.string.reporte_cargas_pdf_cantidad_total), cantidad)
            ),
            columnas = columnas(),
            filas = cargas.map { it.celdas() }
        )
        dibujante.escribir(contenido, salida)
    }

    /** El ticket (fld_imageTicket) no va en el reporte: es una foto y no aporta en una tabla. */
    private fun columnas() = listOf(
        ColumnaPdf(texto(R.string.pdf_label_date), 95f),
        ColumnaPdf(texto(R.string.reporte_cargas_pdf_vehiculo), 130f),
        ColumnaPdf(texto(R.string.fue_section_label), 110f),
        ColumnaPdf(texto(R.string.fue_cantidad), 70f, alDerecha = true),
        ColumnaPdf(texto(R.string.fue_monto), 70f, alDerecha = true),
        ColumnaPdf(texto(R.string.fue_estacion_label), 110f),
        ColumnaPdf(texto(R.string.fue_odometro), 65f, alDerecha = true),
        ColumnaPdf(texto(R.string.reporte_cargas_pdf_tanque), 45f, alDerecha = true),
        ColumnaPdf(texto(R.string.reporte_cargas_pdf_ubicacion), 87f)
    )

    private fun FuelingRecord.celdas(): List<String> = listOf(
        fechaLocal(),
        vehicle.ifBlank { SIN_DATO_PDF },
        fuelType.ifBlank { SIN_DATO_PDF },
        units.ifBlank { SIN_DATO_PDF },
        amount.ifBlank { SIN_DATO_PDF },
        station.ifBlank { SIN_DATO_PDF },
        "%,d".format(Locale.US, odometer),
        if (tankPercentage > 0) "$tankPercentage%" else SIN_DATO_PDF,
        if (hasCoordinates) "%.4f, %.4f".format(Locale.US, lat, lon) else SIN_DATO_PDF
    )

    /** Igual que el historial: la fecha llega sin zona y se interpreta como UTC. */
    private fun FuelingRecord.fechaLocal(): String = runCatching {
        Commons.parseUtcDate(fuelingDate).atZone(ZoneId.systemDefault()).format(formatoFechaHora)
    }.getOrDefault(fuelingDate)

    private fun texto(id: Int) = context.getString(id)
}
