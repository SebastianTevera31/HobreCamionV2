package com.rfz.appflotal.data.local.reportes

import android.content.Context
import com.rfz.appflotal.data.model.fueling.ReporteCargasPdf
import com.rfz.appflotal.di.dispatchers.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import javax.inject.Inject

/** Carpeta declarada en provider_paths.xml; así la UI puede compartir el archivo con FileProvider. */
private const val CARPETA_PDFS = "shared_pdfs"

/** Guarda en la caché los PDF que arma la app; la base de datos no interviene. */
class AlmacenReportesPdf @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher
) {
    /** [escribir] recibe el archivo abierto; si falla, no queda un PDF a medias. */
    suspend fun guardar(nombre: String, escribir: (OutputStream) -> Unit): ReporteCargasPdf =
        withContext(io) {
            val carpeta = File(context.cacheDir, CARPETA_PDFS).apply { mkdirs() }
            val temporal = File(carpeta, "$nombre.tmp")
            try {
                temporal.outputStream().use(escribir)
                val archivo = File(carpeta, nombre)
                archivo.delete()
                check(temporal.renameTo(archivo)) { "No se pudo guardar el PDF" }
                ReporteCargasPdf(ruta = archivo.absolutePath, nombre = nombre, tamanoBytes = archivo.length())
            } finally {
                temporal.delete()
            }
        }
}
