package com.rfz.appflotal.data.local.reportes

import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import com.rfz.appflotal.data.model.report.ArchivoDescargado
import com.rfz.appflotal.di.dispatchers.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import javax.inject.Inject

/**
 * Guarda archivos en la carpeta pública Descargas. Desde Android 10 (minSdk 29)
 * MediaStore no pide permiso para escribir ahí.
 */
class AlmacenDescargas @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    suspend fun guardarPdf(nombre: String, escribir: (OutputStream) -> Unit): ArchivoDescargado =
        withContext(ioDispatcher) {
            // Se arma en memoria primero para no dejar un archivo a medias si falla el dibujo.
            val bytes = ByteArrayOutputStream().also(escribir).toByteArray()
            val resolver = context.contentResolver
            val valores = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, nombre)
                put(MediaStore.MediaColumns.MIME_TYPE, MIME_PDF)
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = checkNotNull(resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, valores)) {
                "MediaStore no creó el archivo $nombre"
            }
            try {
                checkNotNull(resolver.openOutputStream(uri)) { "No se pudo abrir $uri" }.use { it.write(bytes) }
                resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            } catch (e: Throwable) {
                resolver.delete(uri, null, null)
                throw e
            }
            // Si ya existía uno igual, Android le agrega " (1)" al nombre.
            val nombreFinal = resolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
                ?: nombre
            ArchivoDescargado(uri = uri.toString(), nombre = nombreFinal, tamanoBytes = bytes.size.toLong())
        }

    private companion object {
        const val MIME_PDF = "application/pdf"
    }
}
