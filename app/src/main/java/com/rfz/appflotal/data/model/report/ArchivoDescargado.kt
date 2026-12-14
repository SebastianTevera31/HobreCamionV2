package com.rfz.appflotal.data.model.report

/** PDF guardado en Descargas; [uri] va como texto para que el ViewModel no dependa de android.net.Uri. */
data class ArchivoDescargado(
    val uri: String,
    val nombre: String,
    val tamanoBytes: Long
)
