package com.rfz.appflotal.presentation.ui.reportes.ui.cargas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rfz.appflotal.R
import com.rfz.appflotal.data.model.catalog.FuelTypeItem
import com.rfz.appflotal.data.model.fueling.RangoReporte
import com.rfz.appflotal.data.model.fueling.ReporteCargasPdf
import com.rfz.appflotal.presentation.commons.RequiresInternetNotice
import com.rfz.appflotal.presentation.commons.SimpleTopBar
import com.rfz.appflotal.presentation.theme.Dimens
import com.rfz.appflotal.presentation.theme.HombreCamionTheme
import com.rfz.appflotal.presentation.ui.reportes.pdf.abrirPdf
import com.rfz.appflotal.presentation.ui.reportes.pdf.sharePdf
import com.rfz.appflotal.presentation.ui.reportes.pdf.uriDePdfEnCache
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val FORMATO_FECHA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@Composable
fun ReporteCargasRoute(
    onBack: () -> Unit,
    viewModel: ReporteCargasViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.efectos.collect { efecto ->
            when (efecto) {
                is EfectoReporteCargas.MostrarError -> {
                    // Con acción, Compose lo deja indefinido por defecto y el aviso se quedaba colgado.
                    val resultado = snackbarHostState.showSnackbar(
                        message = context.getString(efecto.error.mensaje()),
                        actionLabel = context.getString(R.string.reintentar),
                        duration = SnackbarDuration.Long
                    )
                    if (resultado == SnackbarResult.ActionPerformed) viewModel.generar()
                }
            }
        }
    }

    // Un error anterior ya no aplica cuando se vuelve a generar.
    LaunchedEffect(uiState.estado) {
        if (uiState.estado == EstadoReporteCargas.Generando) {
            snackbarHostState.currentSnackbarData?.dismiss()
        }
    }

    ReporteCargasContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onSeleccionarAnio = viewModel::seleccionarAnio,
        onSeleccionarMes = viewModel::seleccionarMes,
        onSeleccionarCombustible = viewModel::seleccionarCombustible,
        onReintentarCombustibles = viewModel::cargarCombustibles,
        onGenerar = viewModel::generar,
        onAbrir = { reporte ->
            if (!abrirPdf(context, uriDePdfEnCache(context, reporte.ruta))) {
                scope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.reporte_cargas_sin_visor))
                }
            }
        },
        onCompartir = { reporte -> sharePdf(context, uriDePdfEnCache(context, reporte.ruta)) }
    )
}

@Composable
fun ReporteCargasContent(
    uiState: ReporteCargasUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSeleccionarAnio: (Int) -> Unit,
    onSeleccionarMes: (Int?) -> Unit,
    onSeleccionarCombustible: (Int?) -> Unit,
    onReintentarCombustibles: () -> Unit,
    onGenerar: () -> Unit,
    onAbrir: (ReporteCargasPdf) -> Unit,
    onCompartir: (ReporteCargasPdf) -> Unit,
    modifier: Modifier = Modifier
) {
    val generando = uiState.estado == EstadoReporteCargas.Generando

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            SimpleTopBar(title = stringResource(R.string.reporte_cargas_titulo), onBack = onBack)
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        // Fijo abajo: con los filtros abiertos la acción principal no debe quedar fuera de vista.
        bottomBar = {
            Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
                BotonGenerarReporte(
                    generando = generando,
                    habilitado = uiState.puedeGenerar,
                    onClick = onGenerar,
                    modifier = Modifier.padding(
                        horizontal = Dimens.ScreenHorizontalPadding,
                        vertical = Dimens.PaddingMedium - Dimens.PaddingExtraSmall
                    )
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Dimens.ScreenHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.PaddingMedium)
        ) {
            if (uiState.sinConexion) {
                RequiresInternetNotice(message = stringResource(R.string.reporte_cargas_requiere_internet))
            }

            SeccionReporte(titulo = stringResource(R.string.filtros)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.PaddingSmall)) {
                    SelectorAnio(
                        anios = uiState.anios,
                        seleccionado = uiState.anioSeleccionado,
                        habilitado = !generando,
                        onSeleccionar = onSeleccionarAnio,
                        modifier = Modifier.weight(0.4f)
                    )
                    SelectorMes(
                        meses = uiState.meses,
                        seleccionado = uiState.mesSeleccionado,
                        habilitado = !generando,
                        onSeleccionar = onSeleccionarMes,
                        modifier = Modifier.weight(0.6f)
                    )
                }
                SelectorCombustible(
                    combustibles = uiState.combustibles,
                    seleccionadoId = uiState.combustibleSeleccionadoId,
                    cargando = uiState.combustiblesCargando,
                    fallaron = uiState.combustiblesFallaron,
                    habilitado = !generando,
                    onSeleccionar = onSeleccionarCombustible,
                    onReintentar = onReintentarCombustibles
                )
                uiState.rango?.let { rango -> TextoRango(rango) }
            }

            when (val estado = uiState.estado) {
                is EstadoReporteCargas.Listo -> TarjetaReporteListo(
                    reporte = estado.reporte,
                    generadoA = estado.generadoA,
                    onAbrir = { onAbrir(estado.reporte) },
                    onCompartir = { onCompartir(estado.reporte) }
                )

                EstadoReporteCargas.SinRegistros -> TarjetaSinRegistros()
                EstadoReporteCargas.Inactivo, EstadoReporteCargas.Generando -> Unit
            }
        }
    }
}

@Composable
private fun TextoRango(rango: RangoReporte) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Default.DateRange,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(Dimens.PaddingSmall))
        Text(
            text = stringResource(
                R.string.reporte_cargas_rango,
                rango.inicio.format(FORMATO_FECHA),
                rango.fin.format(FORMATO_FECHA)
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun ErrorReporteCargas.mensaje(): Int = when (this) {
    ErrorReporteCargas.SinConexion -> R.string.reporte_cargas_error_red
    ErrorReporteCargas.Servidor -> R.string.reporte_cargas_error_servidor
    ErrorReporteCargas.PeriodoInvalido -> R.string.reporte_cargas_error_periodo
}

private val estadoPreview = ReporteCargasUiState(
    anios = listOf(2026, 2025, 2024, 2023, 2022),
    anioSeleccionado = 2026,
    meses = (1..12).toList(),
    combustibles = listOf(FuelTypeItem(1, "Magna"), FuelTypeItem(2, "Premium"), FuelTypeItem(3, "Diésel")),
    combustiblesCargando = false,
    combustibleSeleccionadoId = 3,
    rango = RangoReporte(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 9))
)

@Composable
private fun ContentPreview(uiState: ReporteCargasUiState) {
    HombreCamionTheme {
        ReporteCargasContent(
            uiState = uiState,
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onSeleccionarAnio = {},
            onSeleccionarMes = {},
            onSeleccionarCombustible = {},
            onReintentarCombustibles = {},
            onGenerar = {},
            onAbrir = {},
            onCompartir = {}
        )
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "Inactivo")
@Composable
private fun ReporteCargasInactivoPreview() = ContentPreview(estadoPreview)

@Preview(showBackground = true, showSystemUi = true, name = "Generando")
@Composable
private fun ReporteCargasGenerandoPreview() =
    ContentPreview(estadoPreview.copy(estado = EstadoReporteCargas.Generando))

@Preview(showBackground = true, showSystemUi = true, name = "Listo")
@Composable
private fun ReporteCargasListoPreview() = ContentPreview(
    estadoPreview.copy(
        estado = EstadoReporteCargas.Listo(
            reporte = ReporteCargasPdf("", "Cargas_2026_Diesel.pdf", 253_952),
            generadoA = LocalTime.of(14, 32)
        )
    )
)

@Preview(showBackground = true, showSystemUi = true, name = "Sin registros")
@Composable
private fun ReporteCargasSinRegistrosPreview() =
    ContentPreview(estadoPreview.copy(estado = EstadoReporteCargas.SinRegistros))

@Preview(showBackground = true, showSystemUi = true, name = "Sin conexión")
@Composable
private fun ReporteCargasSinConexionPreview() = ContentPreview(
    estadoPreview.copy(sinConexion = true, combustibles = emptyList(), combustiblesFallaron = true)
)
