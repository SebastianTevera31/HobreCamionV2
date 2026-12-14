package com.rfz.appflotal.presentation.ui.reportes.ui.common

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.rfz.appflotal.R
import com.rfz.appflotal.data.model.report.PeriodoReporte
import com.rfz.appflotal.presentation.theme.HombreCamionTheme

private const val COLUMNAS_MESES = 3

/**
 * Salta a cualquier mes con datos en dos toques (año y mes). Solo muestra los meses que existen,
 * así que nunca hay más de 12 a la vista aunque haya varios años de registros.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaElegirMes(
    periodos: List<PeriodoReporte>,
    indiceSeleccionado: Int,
    onSeleccionar: (Int) -> Unit,
    onCerrar: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        ContenidoElegirMes(
            periodos = periodos,
            indiceSeleccionado = indiceSeleccionado,
            onSeleccionar = { indice ->
                onSeleccionar(indice)
                onCerrar()
            }
        )
    }
}

@Composable
private fun ContenidoElegirMes(
    periodos: List<PeriodoReporte>,
    indiceSeleccionado: Int,
    onSeleccionar: (Int) -> Unit
) {
    val anios = remember(periodos) { periodos.map { it.anio }.distinct() }
    // Abre en el año del mes que se está viendo.
    var anioVisible by rememberSaveable(periodos, indiceSeleccionado) {
        mutableIntStateOf(periodos.getOrNull(indiceSeleccionado)?.anio ?: anios.first())
    }
    val mesesDelAnio = remember(periodos, anioVisible) {
        periodos.withIndex().filter { it.value.anio == anioVisible }.sortedBy { it.value.mes }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.reporte_mensual_elegir_mes),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
        )

        if (anios.size > 1) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                anios.forEach { anio ->
                    val elegido = anio == anioVisible
                    FilterChip(
                        selected = elegido,
                        onClick = { anioVisible = anio },
                        label = { Text(anio.toString()) },
                        leadingIcon = if (elegido) {
                            { Icon(Icons.Filled.Check, contentDescription = null) }
                        } else {
                            null
                        }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            mesesDelAnio.chunked(COLUMNAS_MESES).forEach { fila ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    fila.forEach { (indice, periodo) ->
                        BotonMes(
                            periodo = periodo,
                            seleccionado = indice == indiceSeleccionado,
                            onClick = { onSeleccionar(indice) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // Rellena la última fila para que los botones no se estiren.
                    repeat(COLUMNAS_MESES - fila.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun BotonMes(
    periodo: PeriodoReporte,
    seleccionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val descripcion = periodo.nombre()
    val contenido: @Composable () -> Unit = {
        Text(text = periodo.nombreMesCorto(), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    val estilo = modifier
        .height(48.dp)
        .semantics { contentDescription = descripcion }

    if (seleccionado) {
        Button(onClick = onClick, modifier = estilo) { contenido() }
    } else {
        OutlinedButton(onClick = onClick, modifier = estilo) { contenido() }
    }
}

@Preview(showBackground = true)
@Composable
private fun ElegirMesVariosAniosPreview() {
    HombreCamionTheme {
        ContenidoElegirMes(
            periodos = listOf(
                PeriodoReporte(2026, 11), PeriodoReporte(2026, 10), PeriodoReporte(2026, 8),
                PeriodoReporte(2026, 3), PeriodoReporte(2026, 1), PeriodoReporte(2025, 12),
                PeriodoReporte(2025, 6), PeriodoReporte(2024, 9)
            ),
            indiceSeleccionado = 0,
            onSeleccionar = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ElegirMesUnAnioPreview() {
    HombreCamionTheme {
        ContenidoElegirMes(
            periodos = listOf(PeriodoReporte(2026, 11), PeriodoReporte(2026, 1)),
            indiceSeleccionado = 1,
            onSeleccionar = {}
        )
    }
}
