package com.rfz.appflotal.presentation.ui.reportes.pdf

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** El archivo vive en cache/shared_pdfs, carpeta que expone provider_paths.xml. */
fun uriDePdfEnCache(context: Context, ruta: String): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(ruta))

/** Devuelve false si el teléfono no tiene una app que abra PDF. */
fun abrirPdf(context: Context, uri: Uri): Boolean {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/pdf")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}
