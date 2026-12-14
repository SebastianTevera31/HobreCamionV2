package com.rfz.appflotal.presentation.ui.reportes.ui.fuel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rfz.appflotal.R
import com.rfz.appflotal.data.model.report.FuelConsumptionReportResponse
import com.rfz.appflotal.data.model.report.agruparPorPeriodo
import com.rfz.appflotal.presentation.theme.HombreCamionTheme
import com.rfz.appflotal.presentation.ui.reportes.ui.common.PantallaReporteMensual
import com.rfz.appflotal.presentation.ui.reportes.ui.common.ReporteMensualUiState
import com.rfz.appflotal.presentation.ui.reportes.ui.common.RutaReporteMensual
import com.rfz.appflotal.presentation.ui.reportes.ui.common.conMeses
import com.rfz.appflotal.presentation.ui.utils.LoadState

@Composable
fun FuelConsumptionReportRoute(
    onBack: () -> Unit,
    viewModel: FuelReportViewModel = hiltViewModel()
) {
    RutaReporteMensual(
        viewModel = viewModel,
        titulo = stringResource(R.string.consumo_combustible),
        descripcion = stringResource(R.string.seleccione_periodo_fuel),
        onBack = onBack
    ) { reporte ->
        FuelConsumptionInfoCard(report = reporte)
    }
}

@Composable
fun FuelConsumptionReportContent(
    uiState: ReporteMensualUiState<FuelConsumptionReportResponse>,
    onSeleccionarPeriodo: (Int) -> Unit,
    onReintentar: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    PantallaReporteMensual(
        titulo = stringResource(R.string.consumo_combustible),
        descripcion = stringResource(R.string.seleccione_periodo_fuel),
        uiState = uiState,
        onSeleccionarPeriodo = onSeleccionarPeriodo,
        onReintentar = onReintentar,
        onBack = onBack,
        modifier = modifier
    ) { reporte ->
        FuelConsumptionInfoCard(report = reporte)
    }
}

@Composable
fun FuelConsumptionInfoCard(
    report: FuelConsumptionReportResponse,
    modifier: Modifier = Modifier
) {
    FichaInformativa(modifier) {
        InfoRow(label = stringResource(R.string.odometro_mensual), value = report.monthlyOdometer)
        InfoRow(label = stringResource(R.string.combustible_mensual), value = report.monthlyFuel)
        InfoRow(label = stringResource(R.string.numero_cargas), value = report.loadCount.toString())
        InfoRow(label = stringResource(R.string.tipo_combustible), value = report.fuelTypeName)
        InfoRow(label = stringResource(R.string.rendimiento_mensual), value = report.monthlyPerformance)
    }
}

/** Tarjeta "Ficha informativa" compartida por los reportes mensuales. */
@Composable
fun FichaInformativa(
    modifier: Modifier = Modifier,
    filas: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.outline),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.ficha_informativa),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            HorizontalDivider()
            filas()
        }
    }
}

@Composable
fun InfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

private val reportesEjemplo = listOf(
    FuelConsumptionReportResponse("2025 / Diciembre", "139 Km", "420.00 L", 11, "Diésel(Gasóleo)", "0.33 Km/L"),
    FuelConsumptionReportResponse("2026 / Enero", "46 Km", "160.00 L", 4, "Diésel(Gasóleo)", "0.29 Km/L"),
    FuelConsumptionReportResponse("2026 / Noviembre", "12 Km", "690.00 L", 10, "Gasolina", "0.02 Km/L")
)

@Preview(showBackground = true)
@Composable
private fun FuelConsumptionReportExitoPreview() {
    HombreCamionTheme {
        FuelConsumptionReportContent(
            uiState = ReporteMensualUiState<FuelConsumptionReportResponse>()
                .conMeses(reportesEjemplo.agruparPorPeriodo { it.month }),
            onSeleccionarPeriodo = {},
            onReintentar = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FuelConsumptionReportCargandoPreview() {
    HombreCamionTheme {
        FuelConsumptionReportContent(
            uiState = ReporteMensualUiState(),
            onSeleccionarPeriodo = {},
            onReintentar = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FuelConsumptionReportVacioPreview() {
    HombreCamionTheme {
        FuelConsumptionReportContent(
            uiState = ReporteMensualUiState(loadState = LoadState.Success(Unit)),
            onSeleccionarPeriodo = {},
            onReintentar = {},
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FuelConsumptionReportErrorPreview() {
    HombreCamionTheme {
        FuelConsumptionReportContent(
            uiState = ReporteMensualUiState(loadState = LoadState.Error("")),
            onSeleccionarPeriodo = {},
            onReintentar = {},
            onBack = {}
        )
    }
}
