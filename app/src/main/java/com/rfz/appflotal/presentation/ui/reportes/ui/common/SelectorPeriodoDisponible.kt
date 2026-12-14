package com.rfz.appflotal.presentation.ui.reportes.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.rfz.appflotal.R
import com.rfz.appflotal.data.model.report.PeriodoReporte
import com.rfz.appflotal.presentation.theme.HombreCamionTheme

/**
 * Elige entre los meses que sí tienen datos. [periodos] va del más reciente al más antiguo,
 * así que "anterior" avanza en el índice.
 */
@Composable
fun SelectorPeriodoDisponible(
    periodos: List<PeriodoReporte>,
    indiceSeleccionado: Int,
    onSeleccionar: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val seleccionado = periodos.getOrNull(indiceSeleccionado) ?: return
    val variosMeses = periodos.size > 1

    TarjetaSelector(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (variosMeses) {
                IconButton(
                    onClick = { onSeleccionar(indiceSeleccionado + 1) },
                    enabled = indiceSeleccionado < periodos.lastIndex
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.reporte_mensual_mes_anterior)
                    )
                }
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (variosMeses) {
                    MenuPeriodos(periodos, indiceSeleccionado, onSeleccionar)
                } else {
                    TextoPeriodo(seleccionado, Modifier.padding(vertical = 12.dp))
                }
            }
            if (variosMeses) {
                IconButton(
                    onClick = { onSeleccionar(indiceSeleccionado - 1) },
                    enabled = indiceSeleccionado > 0
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.reporte_mensual_mes_siguiente)
                    )
                }
            }
        }
        Text(
            text = pluralStringResource(R.plurals.reporte_mensual_meses_con_datos, periodos.size, periodos.size),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
private fun MenuPeriodos(
    periodos: List<PeriodoReporte>,
    indiceSeleccionado: Int,
    onSeleccionar: (Int) -> Unit
) {
    // Abrir la hoja es estado efímero de la vista, como un menú desplegable.
    var abierto by rememberSaveable { mutableStateOf(false) }

    TextButton(onClick = { abierto = true }) {
        TextoPeriodo(periodos[indiceSeleccionado])
        Icon(Icons.Filled.ArrowDropDown, contentDescription = stringResource(R.string.reporte_mensual_elegir_mes))
    }
    if (abierto) {
        HojaElegirMes(
            periodos = periodos,
            indiceSeleccionado = indiceSeleccionado,
            onSeleccionar = onSeleccionar,
            onCerrar = { abierto = false }
        )
    }
}

@Composable
private fun TextoPeriodo(periodo: PeriodoReporte, modifier: Modifier = Modifier) {
    Text(
        text = periodo.nombre(),
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
    )
}

@Composable
private fun TarjetaSelector(modifier: Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp), content = contenido)
    }
}

/** Bloques de relleno mientras llega el reporte, para no tapar la pantalla con un diálogo. */
@Composable
fun ReporteMensualCargando(modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        BloqueRelleno(Modifier.height(80.dp))
        BloqueRelleno(Modifier.height(280.dp))
    }
}

@Composable
private fun BloqueRelleno(modifier: Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp))
    )
}

/** Mensaje cuando el servidor no tiene ningún mes con registros. */
@Composable
fun ReporteMensualVacio(modifier: Modifier = Modifier) {
    TarjetaSelector(modifier) {
        Text(
            text = stringResource(R.string.reporte_mensual_sin_meses),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(16.dp)
                .align(Alignment.CenterHorizontally)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SelectorPeriodoDisponiblePreview() {
    HombreCamionTheme {
        SelectorPeriodoDisponible(
            periodos = listOf(PeriodoReporte(2026, 11), PeriodoReporte(2026, 1), PeriodoReporte(2025, 12)),
            indiceSeleccionado = 0,
            onSeleccionar = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SelectorPeriodoUnMesPreview() {
    HombreCamionTheme {
        SelectorPeriodoDisponible(
            periodos = listOf(PeriodoReporte(2026, 11)),
            indiceSeleccionado = 0,
            onSeleccionar = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ReporteMensualCargandoPreview() {
    HombreCamionTheme { ReporteMensualCargando(Modifier.padding(16.dp)) }
}
