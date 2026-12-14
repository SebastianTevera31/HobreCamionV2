package com.rfz.appflotal.presentation.ui.reportes.ui.cargas

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rfz.appflotal.R
import com.rfz.appflotal.data.model.catalog.FuelTypeItem
import com.rfz.appflotal.data.model.fueling.ReporteCargasPdf
import com.rfz.appflotal.presentation.theme.Dimens
import java.time.LocalTime
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val FORMATO_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/** Contenedor blanco con título, igual que la tarjeta de filtros del historial de cargas. */
@Composable
fun SeccionReporte(
    titulo: String,
    modifier: Modifier = Modifier,
    contenido: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(Dimens.PaddingMedium),
            verticalArrangement = Arrangement.spacedBy(Dimens.PaddingSmall)
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            contenido()
        }
    }
}

/**
 * Campo de solo lectura con menú: base de los tres filtros. [clave] null es una opción válida
 * ("Todo el año", "Todos"), por eso las opciones van como pares y no como índices.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <K> CampoDesplegable(
    etiqueta: String,
    valor: String,
    opciones: List<Pair<K, String>>,
    habilitado: Boolean,
    onSeleccionar: (K) -> Unit,
    modifier: Modifier = Modifier,
    iconoInicial: ImageVector? = null,
    iconoFinal: (@Composable () -> Unit)? = null,
    textoAyuda: String? = null,
    conError: Boolean = false
) {
    var expandido by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expandido,
        onExpandedChange = { if (habilitado) expandido = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = valor,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            enabled = habilitado,
            isError = conError,
            label = { Text(etiqueta) },
            leadingIcon = iconoInicial?.let { { Icon(it, contentDescription = null) } },
            trailingIcon = iconoFinal ?: { ExposedDropdownMenuDefaults.TrailingIcon(expandido) },
            supportingText = textoAyuda?.let { { Text(it) } },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
            opciones.forEach { (clave, texto) ->
                DropdownMenuItem(
                    text = { Text(texto) },
                    onClick = {
                        onSeleccionar(clave)
                        expandido = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}

@Composable
fun SelectorAnio(
    anios: List<Int>,
    seleccionado: Int,
    habilitado: Boolean,
    onSeleccionar: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    CampoDesplegable(
        etiqueta = stringResource(R.string.reporte_cargas_anio),
        valor = seleccionado.toString(),
        opciones = anios.map { it to it.toString() },
        habilitado = habilitado,
        onSeleccionar = onSeleccionar,
        modifier = modifier
    )
}

/** En el año en curso solo llegan los meses que ya empezaron. */
@Composable
fun SelectorMes(
    meses: List<Int>,
    seleccionado: Int?,
    habilitado: Boolean,
    onSeleccionar: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val todoElAnio = stringResource(R.string.reporte_cargas_todo_el_anio)
    CampoDesplegable(
        etiqueta = stringResource(R.string.mes),
        valor = seleccionado?.let(::nombreMes) ?: todoElAnio,
        opciones = listOf<Pair<Int?, String>>(null to todoElAnio) + meses.map { it to nombreMes(it) },
        habilitado = habilitado,
        onSeleccionar = onSeleccionar,
        modifier = modifier
    )
}

/** Si el catálogo falla, "Todos" sigue disponible: el reporte no depende del filtro. */
@Composable
fun SelectorCombustible(
    combustibles: List<FuelTypeItem>,
    seleccionadoId: Int?,
    cargando: Boolean,
    fallaron: Boolean,
    habilitado: Boolean,
    onSeleccionar: (Int?) -> Unit,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todos = stringResource(R.string.todos)
    val iconoFinal: (@Composable () -> Unit)? = when {
        cargando -> {
            { CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp) }
        }

        fallaron -> {
            {
                IconButton(onClick = onReintentar) {
                    Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.reintentar))
                }
            }
        }

        else -> null
    }
    CampoDesplegable(
        etiqueta = stringResource(R.string.reporte_cargas_combustible),
        valor = combustibles.firstOrNull { it.id == seleccionadoId }?.description ?: todos,
        opciones = listOf<Pair<Int?, String>>(null to todos) + combustibles.map { it.id to it.description },
        habilitado = habilitado && !cargando,
        onSeleccionar = onSeleccionar,
        modifier = modifier,
        iconoInicial = Icons.Default.LocalGasStation,
        iconoFinal = iconoFinal,
        textoAyuda = if (fallaron) stringResource(R.string.fue_error_catalogo) else null,
        conError = fallaron
    )
}

@Composable
fun BotonGenerarReporte(
    generando: Boolean,
    habilitado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = habilitado,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        if (generando) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Spacer(modifier = Modifier.width(Dimens.PaddingSmall))
            Text(stringResource(R.string.reporte_cargas_generando), fontWeight = FontWeight.Bold)
        } else {
            Icon(Icons.Default.PictureAsPdf, contentDescription = null)
            Spacer(modifier = Modifier.width(Dimens.PaddingSmall))
            Text(stringResource(R.string.reporte_cargas_generar), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TarjetaReporteListo(
    reporte: ReporteCargasPdf,
    generadoA: LocalTime,
    onAbrir: () -> Unit,
    onCompartir: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tamano = remember(reporte.tamanoBytes) { Formatter.formatShortFileSize(context, reporte.tamanoBytes) }

    SeccionReporte(titulo = stringResource(R.string.reporte_cargas_listo), modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.PictureAsPdf,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.width(Dimens.PaddingSmall))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reporte.nombre,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.reporte_cargas_detalle, tamano, generadoA.format(FORMATO_HORA)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.PaddingSmall)
        ) {
            OutlinedButton(
                onClick = onAbrir,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(Dimens.PaddingExtraSmall))
                Text(stringResource(R.string.reporte_cargas_abrir))
            }
            Button(
                onClick = onCompartir,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(Dimens.PaddingExtraSmall))
                Text(stringResource(R.string.reporte_cargas_compartir))
            }
        }
    }
}

@Composable
fun TarjetaSinRegistros(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Dimens.PaddingMedium),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.PaddingExtraSmall)
    ) {
        Icon(
            imageVector = Icons.Default.EventBusy,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(40.dp)
        )
        Text(
            text = stringResource(R.string.reporte_cargas_sin_registros),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = stringResource(R.string.reporte_cargas_sin_registros_sugerencia),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun nombreMes(mes: Int): String =
    Month.of(mes).getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault())
        .replaceFirstChar { it.titlecase(Locale.getDefault()) }
