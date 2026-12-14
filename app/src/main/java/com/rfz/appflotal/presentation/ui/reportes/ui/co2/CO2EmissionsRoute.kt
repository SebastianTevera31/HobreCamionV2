package com.rfz.appflotal.presentation.ui.reportes.ui.co2

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import com.rfz.appflotal.R
import com.rfz.appflotal.data.model.report.CO2EmissionsReportResponse
import com.rfz.appflotal.data.model.report.agruparPorPeriodo
import com.rfz.appflotal.presentation.theme.HombreCamionTheme
import com.rfz.appflotal.presentation.ui.reportes.ui.common.PantallaReporteMensual
import com.rfz.appflotal.presentation.ui.reportes.ui.common.ReporteMensualUiState
import com.rfz.appflotal.presentation.ui.reportes.ui.common.RutaReporteMensual
import com.rfz.appflotal.presentation.ui.reportes.ui.common.conMeses
import com.rfz.appflotal.presentation.ui.reportes.ui.fuel.FichaInformativa
import com.rfz.appflotal.presentation.ui.reportes.ui.fuel.InfoRow

@Composable
fun Co2EmissionReportRoute(
    onBack: () -> Unit,
    viewModel: CO2ReportViewModel = hiltViewModel()
) {
    RutaReporteMensual(
        viewModel = viewModel,
        titulo = stringResource(R.string.emisiones_co2),
        descripcion = stringResource(R.string.seleccione_periodo_co2),
        onBack = onBack
    ) { reporte ->
        Co2EmissionsInfoCard(report = reporte)
    }
}

@Composable
fun CO2EmissionReportContent(
    uiState: ReporteMensualUiState<CO2EmissionsReportResponse>,
    onSeleccionarPeriodo: (Int) -> Unit,
    onReintentar: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    PantallaReporteMensual(
        titulo = stringResource(R.string.emisiones_co2),
        descripcion = stringResource(R.string.seleccione_periodo_co2),
        uiState = uiState,
        onSeleccionarPeriodo = onSeleccionarPeriodo,
        onReintentar = onReintentar,
        onBack = onBack,
        modifier = modifier
    ) { reporte ->
        Co2EmissionsInfoCard(report = reporte)
    }
}

@Composable
fun Co2EmissionsInfoCard(
    report: CO2EmissionsReportResponse,
    modifier: Modifier = Modifier
) {
    FichaInformativa(modifier) {
        InfoRow(label = stringResource(R.string.odometro_mensual), value = report.monthlyOdometer)
        InfoRow(label = stringResource(R.string.emisiones_mensuales), value = report.monthlyCO2Emissions)
        InfoRow(label = stringResource(R.string.tipo_combustible), value = report.fuelTypeName)
    }
}

@Preview(showBackground = true)
@Composable
private fun CO2EmissionReportPreview() {
    val reportes = listOf(
        CO2EmissionsReportResponse("2025 / Diciembre", "139 Km", "1,125.60 kg", "Diésel(Gasóleo)"),
        CO2EmissionsReportResponse("2026 / Noviembre", "12 Km", "1,601.10 kg", "Gasolina")
    )
    HombreCamionTheme {
        CO2EmissionReportContent(
            uiState = ReporteMensualUiState<CO2EmissionsReportResponse>()
                .conMeses(reportes.agruparPorPeriodo { it.month }),
            onSeleccionarPeriodo = {},
            onReintentar = {},
            onBack = {}
        )
    }
}
