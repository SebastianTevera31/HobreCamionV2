package com.rfz.appflotal.presentation.ui.reportes.ui.fuel

import com.rfz.appflotal.data.model.report.FuelConsumptionReportResponse
import com.rfz.appflotal.domain.report.DescargarReporteConsumoUseCase
import com.rfz.appflotal.domain.report.GetFuelConsumptionUseCase
import com.rfz.appflotal.domain.wifi.WifiUseCase
import com.rfz.appflotal.presentation.ui.reportes.ui.common.ReporteMensualViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class FuelReportViewModel @Inject constructor(
    getFuelConsumptionUseCase: GetFuelConsumptionUseCase,
    descargarReporteConsumoUseCase: DescargarReporteConsumoUseCase,
    wifiUseCase: WifiUseCase
) : ReporteMensualViewModel<FuelConsumptionReportResponse>(
    obtener = { getFuelConsumptionUseCase() },
    mesDe = { it.month },
    descargarMeses = { descargarReporteConsumoUseCase(it) },
    wifiUseCase = wifiUseCase
)
