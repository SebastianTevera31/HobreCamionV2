package com.rfz.appflotal.presentation.ui.reportes.ui.common

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rfz.appflotal.R
import com.rfz.appflotal.presentation.commons.ErrorView
import com.rfz.appflotal.presentation.commons.RequiresInternetNotice
import com.rfz.appflotal.presentation.commons.SimpleTopBar
import com.rfz.appflotal.presentation.ui.reportes.pdf.abrirPdf
import com.rfz.appflotal.presentation.ui.reportes.pdf.sharePdf
import com.rfz.appflotal.presentation.ui.utils.LoadState

/** Conecta un [ReporteMensualViewModel] con la pantalla y resuelve abrir y compartir el PDF. */
@Composable
fun <T> RutaReporteMensual(
    viewModel: ReporteMensualViewModel<T>,
    titulo: String,
    descripcion: String,
    onBack: () -> Unit,
    ficha: @Composable (T) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val sinVisor = stringResource(R.string.reporte_cargas_sin_visor)

    PantallaReporteMensual(
        titulo = titulo,
        descripcion = descripcion,
        uiState = uiState,
        onSeleccionarPeriodo = viewModel::seleccionarPeriodo,
        onReintentar = viewModel::loadData,
        onBack = onBack,
        acciones = AccionesDescarga(
            abrir = viewModel::abrirDescarga,
            cerrar = viewModel::cerrarDescarga,
            elegirAlcance = viewModel::elegirAlcance,
            descargar = viewModel::descargar,
            abrirArchivo = { archivo ->
                if (!abrirPdf(context, archivo.uri.toUri())) {
                    Toast.makeText(context, sinVisor, Toast.LENGTH_SHORT).show()
                }
            },
            compartirArchivo = { archivo -> sharePdf(context, archivo.uri.toUri()) }
        ),
        ficha = ficha
    )
}

/** Estructura común de los reportes por mes: selector de meses con datos, fichas y descarga. */
@Composable
fun <T> PantallaReporteMensual(
    titulo: String,
    descripcion: String,
    uiState: ReporteMensualUiState<T>,
    onSeleccionarPeriodo: (Int) -> Unit,
    onReintentar: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    acciones: AccionesDescarga = AccionesDescarga(),
    ficha: @Composable (T) -> Unit
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            SimpleTopBar(title = titulo, onBack = onBack, showBackButton = true, subTitle = "")
        },
        bottomBar = {
            if (uiState.puedeDescargar) BarraDescarga(onClick = acciones.abrir)
        }
    ) { innerPadding ->
        if (uiState.loadState is LoadState.Error) {
            ErrorView(
                modifier = Modifier.padding(innerPadding),
                showRetryButton = true,
                onRetry = onReintentar
            )
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = descripcion,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (uiState.isOffline) {
                RequiresInternetNotice(message = stringResource(R.string.reportes_requiere_internet))
            }

            when {
                uiState.loadState is LoadState.Loading && uiState.meses.isEmpty() -> ReporteMensualCargando()
                uiState.meses.isEmpty() -> ReporteMensualVacio()
                else -> {
                    SelectorPeriodoDisponible(
                        periodos = uiState.periodos,
                        indiceSeleccionado = uiState.indiceSeleccionado,
                        onSeleccionar = onSeleccionarPeriodo
                    )
                    uiState.registrosSeleccionados.forEach { ficha(it) }
                }
            }
        }
    }

    HojaDescargaReporte(
        estado = uiState.descarga,
        periodos = uiState.periodos,
        indiceSeleccionado = uiState.indiceSeleccionado,
        acciones = acciones
    )
}

@Composable
private fun BarraDescarga(onClick: () -> Unit) {
    Surface(shadowElevation = 8.dp) {
        Button(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .height(52.dp)
        ) {
            Icon(Icons.Filled.Download, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.reporte_mensual_descargar))
        }
    }
}
