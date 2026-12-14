package com.rfz.appflotal.data.local.reportes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.rfz.appflotal.R
import com.rfz.appflotal.core.util.Commons
import com.rfz.appflotal.data.model.fueling.EncabezadoReporteCargas
import com.rfz.appflotal.data.model.fueling.FuelingRecord
import com.rfz.appflotal.data.model.fueling.ResumenReporteCargas
import com.rfz.appflotal.data.model.fueling.resumen
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.OutputStream
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

// A4 horizontal, en puntos: la tabla necesita el ancho para sus nueve columnas.
private const val ANCHO_PAGINA = 842
private const val ALTO_PAGINA = 595
private const val MARGEN = 30f
private const val ALTO_ENCABEZADO_TABLA = 20f
private const val ALTO_FILA = 18f
private const val INICIO_TABLA_PRIMERA = 140f
private const val INICIO_TABLA_SIGUIENTES = MARGEN
private const val LIMITE_INFERIOR = ALTO_PAGINA - 40f
private const val RELLENO_CELDA = 4f
private const val SIN_DATO = "—"

private val AZUL = Color.rgb(26, 35, 126)
private val FONDO_ENCABEZADO = Color.rgb(232, 234, 246)
private val FONDO_FILA_PAR = Color.rgb(246, 246, 250)

private val FILAS_PRIMERA_PAGINA =
    ((LIMITE_INFERIOR - INICIO_TABLA_PRIMERA - ALTO_ENCABEZADO_TABLA) / ALTO_FILA).toInt()
private val FILAS_SIGUIENTES =
    ((LIMITE_INFERIOR - INICIO_TABLA_SIGUIENTES - ALTO_ENCABEZADO_TABLA) / ALTO_FILA).toInt()

private class Columna(val titulo: Int, val ancho: Float, val alDerecha: Boolean = false)

/** El ticket (fld_imageTicket) no va en el reporte: es una foto y no aporta en una tabla. */
private val COLUMNAS = listOf(
    Columna(R.string.pdf_label_date, 95f),
    Columna(R.string.reporte_cargas_pdf_vehiculo, 130f),
    Columna(R.string.fue_section_label, 110f),
    Columna(R.string.fue_cantidad, 70f, alDerecha = true),
    Columna(R.string.fue_monto, 70f, alDerecha = true),
    Columna(R.string.fue_estacion_label, 110f),
    Columna(R.string.fue_odometro, 65f, alDerecha = true),
    Columna(R.string.reporte_cargas_pdf_tanque, 45f, alDerecha = true),
    Columna(R.string.reporte_cargas_pdf_ubicacion, 87f)
)

/** Dibuja el PDF del historial de cargas; quién y dónde se guarda lo decide [AlmacenReportesPdf]. */
class GeneradorPdfCargas @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val titulo = pincel(18f, AZUL, negrita = true)
    private val subtitulo = pincel(9f, Color.GRAY)
    private val etiqueta = pincel(10f, Color.DKGRAY, negrita = true)
    private val valor = pincel(10f, Color.BLACK)
    private val encabezadoTabla = pincel(8.5f, AZUL, negrita = true)
    private val celda = pincel(8.5f, Color.BLACK)
    private val pie = pincel(8f, Color.GRAY)
    private val linea = Paint().apply { color = AZUL; strokeWidth = 1.5f }
    private val relleno = Paint().apply { style = Paint.Style.FILL }

    private val formatoFecha get() = DateTimeFormatter.ofPattern(Commons.displayDatePattern())
    private val formatoFechaHora get() = DateTimeFormatter.ofPattern("${Commons.displayDatePattern()} HH:mm")

    fun escribir(cargas: List<FuelingRecord>, encabezado: EncabezadoReporteCargas, salida: OutputStream) {
        val paginas = cargas.paginar()
        val documento = PdfDocument()
        try {
            paginas.forEachIndexed { indice, filas ->
                val info = PdfDocument.PageInfo.Builder(ANCHO_PAGINA, ALTO_PAGINA, indice + 1).create()
                val pagina = documento.startPage(info)
                val canvas = pagina.canvas
                val inicioTabla = if (indice == 0) {
                    dibujarEncabezado(canvas, encabezado, cargas.resumen())
                    INICIO_TABLA_PRIMERA
                } else {
                    INICIO_TABLA_SIGUIENTES
                }
                dibujarTabla(canvas, filas, inicioTabla)
                dibujarPie(canvas, indice + 1, paginas.size)
                documento.finishPage(pagina)
            }
            documento.writeTo(salida)
        } finally {
            documento.close()
        }
    }

    private fun List<FuelingRecord>.paginar(): List<List<FuelingRecord>> {
        val primera = take(FILAS_PRIMERA_PAGINA)
        val resto = drop(FILAS_PRIMERA_PAGINA).chunked(FILAS_SIGUIENTES)
        return listOf(primera) + resto
    }

    private fun dibujarEncabezado(canvas: Canvas, encabezado: EncabezadoReporteCargas, resumen: ResumenReporteCargas) {
        dibujarLogo(canvas)
        canvas.drawText(context.getString(R.string.reporte_cargas_pdf_titulo), MARGEN, 45f, titulo)
        canvas.drawText(context.getString(R.string.pdf_system_name), MARGEN, 60f, subtitulo)
        canvas.drawLine(MARGEN, 72f, ANCHO_PAGINA - MARGEN, 72f, linea)

        val periodo = "${encabezado.rango.inicio.format(formatoFecha)} – ${encabezado.rango.fin.format(formatoFecha)}"
        val combustible = encabezado.combustible ?: context.getString(R.string.todos)
        dibujarDato(canvas, R.string.reporte_cargas_periodo, periodo, MARGEN, 92f)
        dibujarDato(canvas, R.string.reporte_cargas_combustible, combustible, MARGEN, 108f)
        dibujarDato(canvas, R.string.reporte_cargas_pdf_generado, LocalDateTime.now().format(formatoFechaHora), MARGEN, 124f)

        val cantidad = resumen.cantidadPorUnidad.entries
            .joinToString(" · ") { (unidad, total) -> "%,.2f %s".format(Locale.US, total, unidad) }
            .ifEmpty { SIN_DATO }
        val columnaResumen = ANCHO_PAGINA / 2f
        dibujarDato(canvas, R.string.reporte_cargas_pdf_total_cargas, resumen.totalCargas.toString(), columnaResumen, 92f)
        dibujarDato(canvas, R.string.reporte_cargas_pdf_monto_total, "$%,.2f".format(Locale.US, resumen.montoTotal), columnaResumen, 108f)
        dibujarDato(canvas, R.string.reporte_cargas_pdf_cantidad_total, cantidad, columnaResumen, 124f)
    }

    private fun dibujarLogo(canvas: Canvas) {
        val logo = BitmapFactory.decodeResource(context.resources, R.drawable.logo) ?: return
        val ancho = 70
        val alto = (logo.height.toFloat() / logo.width * ancho).toInt()
        val escalado = Bitmap.createScaledBitmap(logo, ancho, alto, true)
        canvas.drawBitmap(escalado, ANCHO_PAGINA - MARGEN - ancho, 20f, null)
    }

    private fun dibujarDato(canvas: Canvas, etiquetaRes: Int, texto: String, x: Float, y: Float) {
        val rotulo = "${context.getString(etiquetaRes)}: "
        canvas.drawText(rotulo, x, y, etiqueta)
        canvas.drawText(texto, x + etiqueta.measureText(rotulo), y, valor)
    }

    private fun dibujarTabla(canvas: Canvas, filas: List<FuelingRecord>, inicio: Float) {
        relleno.color = FONDO_ENCABEZADO
        canvas.drawRect(MARGEN, inicio, ANCHO_PAGINA - MARGEN, inicio + ALTO_ENCABEZADO_TABLA, relleno)
        dibujarFila(canvas, COLUMNAS.map { context.getString(it.titulo) }, inicio, ALTO_ENCABEZADO_TABLA, encabezadoTabla)

        filas.forEachIndexed { indice, carga ->
            val y = inicio + ALTO_ENCABEZADO_TABLA + indice * ALTO_FILA
            if (indice % 2 == 1) {
                relleno.color = FONDO_FILA_PAR
                canvas.drawRect(MARGEN, y, ANCHO_PAGINA - MARGEN, y + ALTO_FILA, relleno)
            }
            dibujarFila(canvas, carga.celdas(), y, ALTO_FILA, celda)
        }
    }

    private fun dibujarFila(canvas: Canvas, textos: List<String>, y: Float, alto: Float, pincel: Paint) {
        // Línea base centrada verticalmente en la fila.
        val base = y + alto / 2 - (pincel.descent() + pincel.ascent()) / 2
        var x = MARGEN
        COLUMNAS.zip(textos).forEach { (columna, texto) ->
            val disponible = columna.ancho - RELLENO_CELDA * 2
            val recortado = recortar(texto, disponible, pincel)
            val xTexto = if (columna.alDerecha) {
                x + columna.ancho - RELLENO_CELDA - pincel.measureText(recortado)
            } else {
                x + RELLENO_CELDA
            }
            canvas.drawText(recortado, xTexto, base, pincel)
            x += columna.ancho
        }
    }

    private fun dibujarPie(canvas: Canvas, pagina: Int, total: Int) {
        val texto = context.getString(R.string.reporte_cargas_pdf_pagina, pagina, total)
        canvas.drawText(texto, ANCHO_PAGINA - MARGEN - pie.measureText(texto), ALTO_PAGINA - 20f, pie)
    }

    private fun FuelingRecord.celdas(): List<String> = listOf(
        fechaLocal(),
        vehicle.ifBlank { SIN_DATO },
        fuelType.ifBlank { SIN_DATO },
        units.ifBlank { SIN_DATO },
        amount.ifBlank { SIN_DATO },
        station.ifBlank { SIN_DATO },
        "%,d".format(Locale.US, odometer),
        if (tankPercentage > 0) "$tankPercentage%" else SIN_DATO,
        if (hasCoordinates) "%.4f, %.4f".format(Locale.US, lat, lon) else SIN_DATO
    )

    /** Igual que el historial: la fecha llega sin zona y se interpreta como UTC. */
    private fun FuelingRecord.fechaLocal(): String = runCatching {
        Commons.parseUtcDate(fuelingDate).atZone(ZoneId.systemDefault()).format(formatoFechaHora)
    }.getOrDefault(fuelingDate)

    private fun recortar(texto: String, ancho: Float, pincel: Paint): String {
        if (pincel.measureText(texto) <= ancho) return texto
        val caben = pincel.breakText(texto, true, ancho - pincel.measureText("…"), null)
        return texto.take(caben).trimEnd() + "…"
    }

    private fun pincel(tamano: Float, color: Int, negrita: Boolean = false) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = tamano
            this.color = color
            if (negrita) typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
}
