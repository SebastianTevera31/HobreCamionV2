package com.rfz.appflotal.presentation.ui.reportes.ui.co2

import com.rfz.appflotal.data.model.report.CO2EmissionsReportResponse
import com.rfz.appflotal.domain.report.DescargarReporteEmisionesUseCase
import com.rfz.appflotal.domain.report.GetCO2EmissionsUseCase
import com.rfz.appflotal.domain.wifi.WifiUseCase
import com.rfz.appflotal.presentation.ui.reportes.ui.common.ReporteMensualViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class CO2ReportViewModel @Inject constructor(
    getCO2EmissionsUseCase: GetCO2EmissionsUseCase,
    descargarReporteEmisionesUseCase: DescargarReporteEmisionesUseCase,
    wifiUseCase: WifiUseCase
) : ReporteMensualViewModel<CO2EmissionsReportResponse>(
    obtener = { getCO2EmissionsUseCase() },
    mesDe = { it.month },
    descargarMeses = { descargarReporteEmisionesUseCase(it) },
    wifiUseCase = wifiUseCase
)
