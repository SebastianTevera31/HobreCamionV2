package com.rfz.appflotal.presentation.ui.reportes.ui.common

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.rfz.appflotal.R
import com.rfz.appflotal.data.model.report.ArchivoDescargado
import com.rfz.appflotal.data.model.report.PeriodoReporte
import com.rfz.appflotal.presentation.theme.HombreCamionTheme

/** Acciones de la descarga; vacías por defecto para las previews. */
class AccionesDescarga(
    val abrir: () -> Unit = {},
    val cerrar: () -> Unit = {},
    val elegirAlcance: (AlcanceDescarga) -> Unit = {},
    val descargar: () -> Unit = {},
    val abrirArchivo: (ArchivoDescargado) -> Unit = {},
    val compartirArchivo: (ArchivoDescargado) -> Unit = {}
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaDescargaReporte(
    estado: EstadoDescarga,
    periodos: List<PeriodoReporte>,
    indiceSeleccionado: Int,
    acciones: AccionesDescarga
) {
    if (estado == EstadoDescarga.Cerrada) return
    ModalBottomSheet(onDismissRequest = acciones.cerrar) {
        ContenidoHojaDescarga(estado, periodos, indiceSeleccionado, acciones)
    }
}

@Composable
private fun ContenidoHojaDescarga(
    estado: EstadoDescarga,
    periodos: List<PeriodoReporte>,
    indiceSeleccionado: Int,
    acciones: AccionesDescarga
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        when (estado) {
            is EstadoDescarga.Lista -> ArchivoListo(estado.archivo, acciones)
            is EstadoDescarga.Eligiendo -> OpcionesDescarga(
                alcance = estado.alcance,
                generando = false,
                fallo = estado.fallo,
                periodos = periodos,
                indiceSeleccionado = indiceSeleccionado,
                acciones = acciones
            )
            is EstadoDescarga.Generando -> OpcionesDescarga(
                alcance = estado.alcance,
                generando = true,
                fallo = false,
                periodos = periodos,
                indiceSeleccionado = indiceSeleccionado,
                acciones = acciones
            )
            EstadoDescarga.Cerrada -> Unit
        }
    }
}

@Composable
private fun OpcionesDescarga(
    alcance: AlcanceDescarga,
    generando: Boolean,
    fallo: Boolean,
    periodos: List<PeriodoReporte>,
    indiceSeleccionado: Int,
    acciones: AccionesDescarga
) {
    Text(
        text = stringResource(R.string.reporte_mensual_descargar),
        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
    )

    // Con un solo mes ambas opciones darían el mismo PDF, así que no se pregunta.
    if (periodos.size > 1) {
        val masAntiguo = periodos.min()
        val masReciente = periodos.max()
        Column(Modifier.selectableGroup()) {
            OpcionAlcance(
                titulo = periodos[indiceSeleccionado].nombre(),
                detalle = stringResource(R.string.reporte_mensual_mes_seleccionado_detalle),
                seleccionada = alcance == AlcanceDescarga.MesSeleccionado,
                habilitada = !generando,
                onClick = { acciones.elegirAlcance(AlcanceDescarga.MesSeleccionado) }
            )
            OpcionAlcance(
                titulo = stringResource(R.string.reporte_mensual_todos_los_meses),
                detalle = pluralStringResource(R.plurals.reporte_mensual_meses_con_datos, periodos.size, periodos.size) +
                    " · ${masAntiguo.nombre()} – ${masReciente.nombre()}",
                seleccionada = alcance == AlcanceDescarga.TodosLosMeses,
                habilitada = !generando,
                onClick = { acciones.elegirAlcance(AlcanceDescarga.TodosLosMeses) }
            )
        }
    } else {
        periodos.firstOrNull()?.let {
            Text(text = it.nombre(), style = MaterialTheme.typography.bodyLarge)
        }
    }

    if (fallo) {
        Text(
            text = stringResource(R.string.reporte_mensual_error_guardar),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error
        )
    }

    Button(
        onClick = acciones.descargar,
        enabled = !generando,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        if (generando) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.reporte_mensual_generando))
        } else {
            Icon(Icons.Filled.Download, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(if (fallo) R.string.reintentar else R.string.reporte_mensual_descargar_pdf))
        }
    }
}

@Composable
private fun OpcionAlcance(
    titulo: String,
    detalle: String,
    seleccionada: Boolean,
    habilitada: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = seleccionada, enabled = habilitada, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = seleccionada, onClick = null, enabled = habilitada)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(text = titulo, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = detalle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ArchivoListo(archivo: ArchivoDescargado, acciones: AccionesDescarga) {
    val context = LocalContext.current
    val tamano = Formatter.formatShortFileSize(context, archivo.tamanoBytes)

    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.reporte_mensual_guardado),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.error)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(text = archivo.nombre, style = MaterialTheme.typography.bodyLarge)
            Text(text = tamano, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = { acciones.abrirArchivo(archivo) }, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.reporte_cargas_abrir))
        }
        Button(onClick = { acciones.compartirArchivo(archivo) }, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.reporte_cargas_compartir))
        }
    }
}

private val periodosEjemplo = listOf(PeriodoReporte(2026, 11), PeriodoReporte(2026, 1), PeriodoReporte(2025, 12))

@Preview(showBackground = true)
@Composable
private fun HojaDescargaEligiendoPreview() {
    HombreCamionTheme {
        ContenidoHojaDescarga(EstadoDescarga.Eligiendo(AlcanceDescarga.MesSeleccionado), periodosEjemplo, 0, AccionesDescarga())
    }
}

@Preview(showBackground = true)
@Composable
private fun HojaDescargaGenerandoPreview() {
    HombreCamionTheme {
        ContenidoHojaDescarga(EstadoDescarga.Generando(AlcanceDescarga.TodosLosMeses), periodosEjemplo, 0, AccionesDescarga())
    }
}

@Preview(showBackground = true)
@Composable
private fun HojaDescargaErrorPreview() {
    HombreCamionTheme {
        ContenidoHojaDescarga(
            EstadoDescarga.Eligiendo(AlcanceDescarga.TodosLosMeses, fallo = true),
            periodosEjemplo,
            0,
            AccionesDescarga()
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HojaDescargaListaPreview() {
    HombreCamionTheme {
        ContenidoHojaDescarga(
            EstadoDescarga.Lista(ArchivoDescargado("content://ejemplo", "Consumo_2026_11.pdf", 32_768)),
            periodosEjemplo,
            0,
            AccionesDescarga()
        )
    }
}
