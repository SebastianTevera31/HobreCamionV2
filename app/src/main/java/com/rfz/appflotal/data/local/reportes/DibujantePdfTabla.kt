package com.rfz.appflotal.data.local.reportes

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.rfz.appflotal.R
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.OutputStream
import javax.inject.Inject

// A4 horizontal, en puntos: el ancho útil (782) es la suma de los anchos de columna.
private const val ANCHO_PAGINA = 842
private const val ALTO_PAGINA = 595
private const val MARGEN = 30f
private const val ALTO_ENCABEZADO_TABLA = 20f
private const val ALTO_FILA = 18f
private const val INICIO_TABLA_PRIMERA = 140f
private const val INICIO_TABLA_SIGUIENTES = MARGEN
private const val LIMITE_INFERIOR = ALTO_PAGINA - 40f
private const val RELLENO_CELDA = 4f
private const val Y_LINEA_ENCABEZADO = 72f
private const val MARGEN_SUPERIOR_LOGO = 14f
private const val SEPARACION_LOGO = 6f
private const val ANCHO_MAX_LOGO = 110f
private val Y_DATOS = listOf(92f, 108f, 124f)

private val AZUL = Color.rgb(26, 35, 126)
private val FONDO_ENCABEZADO = Color.rgb(232, 234, 246)
private val FONDO_FILA_PAR = Color.rgb(246, 246, 250)

private val FILAS_PRIMERA_PAGINA =
    ((LIMITE_INFERIOR - INICIO_TABLA_PRIMERA - ALTO_ENCABEZADO_TABLA) / ALTO_FILA).toInt()
private val FILAS_SIGUIENTES =
    ((LIMITE_INFERIOR - INICIO_TABLA_SIGUIENTES - ALTO_ENCABEZADO_TABLA) / ALTO_FILA).toInt()

const val SIN_DATO_PDF = "—"

class ColumnaPdf(val titulo: String, val ancho: Float, val alDerecha: Boolean = false)

class DatoPdf(val etiqueta: String, val valor: String)

/** Hasta tres datos por columna en el encabezado; la tabla se pagina sola. */
class ContenidoPdfTabla(
    val titulo: String,
    val datosIzquierda: List<DatoPdf>,
    val datosDerecha: List<DatoPdf>,
    val columnas: List<ColumnaPdf>,
    val filas: List<List<String>>
)

/** Dibuja los reportes en tabla con el mismo encabezado (logo, título y datos) y pie de página. */
class DibujantePdfTabla @Inject constructor(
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

    fun escribir(contenido: ContenidoPdfTabla, salida: OutputStream) {
        val paginas = paginar(contenido.filas)
        val documento = PdfDocument()
        try {
            paginas.forEachIndexed { indice, filas ->
                val info = PdfDocument.PageInfo.Builder(ANCHO_PAGINA, ALTO_PAGINA, indice + 1).create()
                val pagina = documento.startPage(info)
                val canvas = pagina.canvas
                val inicioTabla = if (indice == 0) {
                    dibujarEncabezado(canvas, contenido)
                    INICIO_TABLA_PRIMERA
                } else {
                    INICIO_TABLA_SIGUIENTES
                }
                dibujarTabla(canvas, contenido.columnas, filas, inicioTabla)
                dibujarPie(canvas, indice + 1, paginas.size)
                documento.finishPage(pagina)
            }
            documento.writeTo(salida)
        } finally {
            documento.close()
        }
    }

    private fun paginar(filas: List<List<String>>): List<List<List<String>>> {
        val primera = filas.take(FILAS_PRIMERA_PAGINA)
        val resto = filas.drop(FILAS_PRIMERA_PAGINA).chunked(FILAS_SIGUIENTES)
        return listOf(primera) + resto
    }

    private fun dibujarEncabezado(canvas: Canvas, contenido: ContenidoPdfTabla) {
        dibujarLogo(canvas)
        canvas.drawText(contenido.titulo, MARGEN, 45f, titulo)
        canvas.drawText(context.getString(R.string.pdf_system_name), MARGEN, 60f, subtitulo)
        canvas.drawLine(MARGEN, Y_LINEA_ENCABEZADO, ANCHO_PAGINA - MARGEN, Y_LINEA_ENCABEZADO, linea)

        contenido.datosIzquierda.zip(Y_DATOS).forEach { (dato, y) -> dibujarDato(canvas, dato, MARGEN, y) }
        contenido.datosDerecha.zip(Y_DATOS).forEach { (dato, y) -> dibujarDato(canvas, dato, ANCHO_PAGINA / 2f, y) }
    }

    private fun dibujarLogo(canvas: Canvas) {
        val logo = BitmapFactory.decodeResource(context.resources, R.drawable.logo) ?: return
        // Se ajusta a la franja sobre la línea; escalar solo por ancho lo hacía invadirla.
        val altoFranja = Y_LINEA_ENCABEZADO - SEPARACION_LOGO - MARGEN_SUPERIOR_LOGO
        val escala = minOf(ANCHO_MAX_LOGO / logo.width, altoFranja / logo.height)
        val ancho = logo.width * escala
        val alto = logo.height * escala
        val izquierda = ANCHO_PAGINA - MARGEN - ancho
        val arriba = MARGEN_SUPERIOR_LOGO + (altoFranja - alto) / 2f
        val destino = RectF(izquierda, arriba, izquierda + ancho, arriba + alto)
        canvas.drawBitmap(logo, null, destino, Paint(Paint.FILTER_BITMAP_FLAG))
        logo.recycle()
    }

    private fun dibujarDato(canvas: Canvas, dato: DatoPdf, x: Float, y: Float) {
        val rotulo = "${dato.etiqueta}: "
        canvas.drawText(rotulo, x, y, etiqueta)
        canvas.drawText(dato.valor, x + etiqueta.measureText(rotulo), y, valor)
    }

    private fun dibujarTabla(canvas: Canvas, columnas: List<ColumnaPdf>, filas: List<List<String>>, inicio: Float) {
        relleno.color = FONDO_ENCABEZADO
        canvas.drawRect(MARGEN, inicio, ANCHO_PAGINA - MARGEN, inicio + ALTO_ENCABEZADO_TABLA, relleno)
        dibujarFila(canvas, columnas, columnas.map { it.titulo }, inicio, ALTO_ENCABEZADO_TABLA, encabezadoTabla)

        filas.forEachIndexed { indice, textos ->
            val y = inicio + ALTO_ENCABEZADO_TABLA + indice * ALTO_FILA
            if (indice % 2 == 1) {
                relleno.color = FONDO_FILA_PAR
                canvas.drawRect(MARGEN, y, ANCHO_PAGINA - MARGEN, y + ALTO_FILA, relleno)
            }
            dibujarFila(canvas, columnas, textos, y, ALTO_FILA, celda)
        }
    }

    private fun dibujarFila(
        canvas: Canvas,
        columnas: List<ColumnaPdf>,
        textos: List<String>,
        y: Float,
        alto: Float,
        pincel: Paint
    ) {
        // Línea base centrada verticalmente en la fila.
        val base = y + alto / 2 - (pincel.descent() + pincel.ascent()) / 2
        var x = MARGEN
        columnas.zip(textos).forEach { (columna, texto) ->
            val recortado = recortar(texto, columna.ancho - RELLENO_CELDA * 2, pincel)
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
