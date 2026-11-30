package com.rfz.appflotal.presentation.ui.monitor.screen

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.rfz.appflotal.R
import com.rfz.appflotal.core.util.Commons.hasLinkedMonitor
import com.rfz.appflotal.core.util.Commons.isValidMacAddress
import com.rfz.appflotal.data.network.service.ApiResult
import com.rfz.appflotal.presentation.commons.NoInternetCard
import com.rfz.appflotal.presentation.theme.HombreCamionTheme
import com.rfz.appflotal.presentation.theme.onPrimaryLight
import com.rfz.appflotal.presentation.theme.tertiaryLight
import com.rfz.appflotal.presentation.ui.components.MacTextField
import com.rfz.appflotal.presentation.ui.inicio.ui.PaymentPlanType
import com.rfz.appflotal.presentation.ui.languaje.LocalizedApp
import com.rfz.appflotal.presentation.ui.monitor.viewmodel.ConfigurationItem

@Composable
fun MonitorRegisterDialog(
    configurations: List<ConfigurationItem>,
    isScanning: Boolean,
    registerMonitorStatus: ApiResult<Int>,
    onSuccessRegister: (mac: Int) -> Unit,
    paymentPlan: PaymentPlanType,
    modifier: Modifier = Modifier,
    showCloseButton: Boolean = false,
    // Solo el wizard lo activa: en la primera configuración se envía el total de llantas del
    // diagrama para que el servidor las monte todas; en otro caso se envía numTires = 0.
    mountAllTires: Boolean = false,
    // El servidor solo monta llantas automáticamente al guardar la primera configuración.
    isFirstConfiguration: Boolean = true,
    savedConfiguration: ConfigurationItem? = null,
    // Sin conexión el diálogo queda en solo lectura: muestra lo guardado pero no deja cambiarlo.
    enLinea: Boolean = true,
    monitorSelected: ConfigurationItem? = null,
    macValue: String = "",
    closeText: String,
    onMonitorConfiguration: (ConfigurationItem?) -> Unit,
    onScan: () -> Unit,
    onError: () -> Unit,
    onCloseButton: () -> Unit = {},
    onContinueButton: (mac: String, configuration: ConfigurationItem?, numTires: Int?) -> Unit
) {
    val ctx = LocalContext.current
    var configurationSelected by remember(monitorSelected) { mutableStateOf(monitorSelected) }

    val canChooseNoTpms = paymentPlan == PaymentPlanType.Complete
    val maxTires = configurationSelected?.maxTires ?: 0
    // Al reconfigurar el servidor ya no monta llantas, así que no se envía el total.
    val sendsAllTires = mountAllTires && isFirstConfiguration && canChooseNoTpms && maxTires > 0
    val isConfigurationChanged = !isFirstConfiguration &&
            savedConfiguration != null &&
            configurationSelected != null &&
            configurationSelected?.id != savedConfiguration.id
    var hasTpms by remember { mutableStateOf(true) }

    // Al reabrir, respetar lo guardado: "sin monitor" se guarda como "No Monitor" (no es
    // una MAC). macValue llega del ViewModel después de la primera composición.
    LaunchedEffect(macValue) {
        if (canChooseNoTpms && macValue.isNotBlank() && !hasLinkedMonitor(macValue)) {
            hasTpms = false
        }
    }

    val currentMacAddress = if (isScanning) {
        stringResource(R.string.escaneando)
    } else {
        // "No Monitor" no es una MAC: si el usuario cambia a "Sí", que vea "no disponible".
        macValue.takeIf { hasLinkedMonitor(it) } ?: stringResource(R.string.mac_no_disponible)
    }

    val isMacAddressValid = remember(currentMacAddress) { isValidMacAddress(currentMacAddress) }
    // Una configuración local no tiene id del servidor: hay que esperar al catálogo.
    val puedeGuardar = enLinea && configurations.isNotEmpty() &&
            configurationSelected?.esLocal != true
    val canContinue =
        puedeGuardar && (canChooseNoTpms && !hasTpms || !isScanning && isMacAddressValid)

    LaunchedEffect(registerMonitorStatus) {
        when (registerMonitorStatus) {
            is ApiResult.Error -> {
                Toast.makeText(ctx, registerMonitorStatus.message, Toast.LENGTH_SHORT).show()
                onError()
            }

            is ApiResult.Success -> {
                onSuccessRegister(registerMonitorStatus.data)
            }

            else -> {}
        }
    }

    Dialog(onDismissRequest = {}) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = onPrimaryLight)
        ) {
            LocalizedApp {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp, horizontal = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(
                            if (canChooseNoTpms) R.string.definir_configuracion
                            else R.string.ingresar_datos_monitor
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    if (!enLinea) {
                        NoInternetCard(
                            message = stringResource(R.string.configuracion_monitor_sin_internet)
                        )
                    }

                    DropDownConfigurationMenu(
                        title = R.string.configuracion_monitor,
                        values = configurations,
                        defaultOption = configurationSelected,
                        habilitado = enLinea
                    ) {
                        configurationSelected = it
                        onMonitorConfiguration(it)
                    }

                    if (sendsAllTires) {
                        ConfigurationNote(
                            text = pluralStringResource(
                                R.plurals.aviso_montaje_automatico,
                                maxTires,
                                maxTires
                            ),
                            icon = Icons.Outlined.Info,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    if (isConfigurationChanged) {
                        ConfigurationNote(
                            text = stringResource(R.string.aviso_cambio_configuracion),
                            icon = Icons.Outlined.WarningAmber,
                            containerColor = Color(0xFFFFF3E0),
                            contentColor = Color(0xFF8A4B00)
                        )
                    }

                    if (canChooseNoTpms) {
                        Text(
                            text = stringResource(R.string.tiene_sensor_tpms),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { hasTpms = true },
                                enabled = enLinea,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (hasTpms) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                )
                            ) {
                                Text(stringResource(R.string.si))
                            }

                            Button(
                                onClick = { hasTpms = false },
                                enabled = enLinea,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (!hasTpms) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                )
                            ) {
                                Text(stringResource(R.string.no))
                            }
                        }
                    }

                    if (!canChooseNoTpms || hasTpms) {
                        MacTextField(
                            title = R.string.direcci_n_mac,
                            value = currentMacAddress
                        )

                        Button(
                            onClick = {
                                onScan()
                            },
                            colors = ButtonDefaults.buttonColors(tertiaryLight),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !isScanning && enLinea
                        ) {
                            Text(stringResource(R.string.escanear))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (showCloseButton) {
                            Button(
                                onClick = onCloseButton,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(MaterialTheme.colorScheme.error),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = closeText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val macToSend =
                                    if (canChooseNoTpms && !hasTpms) "No Monitor" else currentMacAddress
                                onContinueButton(
                                    macToSend,
                                    configurationSelected,
                                    if (sendsAllTires) maxTires else null
                                )
                            },
                            enabled = canContinue,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.confirmar),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun MonitorRegisterDialogPreview() {
    HombreCamionTheme {
        MonitorRegisterDialog(
            configurations = listOf(
                ConfigurationItem(1, "TALON 10", "10"),
                ConfigurationItem(2, "TALON 22", "22")
            ),
            isScanning = false,
            registerMonitorStatus = ApiResult.Loading,
            onSuccessRegister = {},
            paymentPlan = PaymentPlanType.Complete,
            showCloseButton = true,
            mountAllTires = true,
            monitorSelected = ConfigurationItem(1, "TALON 10", "10"),
            macValue = "AA:BB:CC:DD:EE:FF",
            closeText = "Cerrar",
            onMonitorConfiguration = {},
            onScan = {},
            onError = {},
            onCloseButton = {},
            onContinueButton = { _, _, _ -> }
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun MonitorRegisterDialogScanningPreview() {
    HombreCamionTheme {
        MonitorRegisterDialog(
            configurations = listOf(
                ConfigurationItem(1, "TALON 10", "10"),
                ConfigurationItem(2, "TALON 22", "22")
            ),
            isScanning = true,
            registerMonitorStatus = ApiResult.Loading,
            onSuccessRegister = {},
            paymentPlan = PaymentPlanType.Complete,
            showCloseButton = true,
            closeText = "Cerrar",
            onMonitorConfiguration = {},
            onScan = {},
            onError = {},
            onCloseButton = {},
            onContinueButton = { _, _, _ -> }
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun MonitorRegisterDialogSinConexionPreview() {
    HombreCamionTheme {
        MonitorRegisterDialog(
            configurations = emptyList(),
            isScanning = false,
            registerMonitorStatus = ApiResult.Loading,
            onSuccessRegister = {},
            paymentPlan = PaymentPlanType.Complete,
            showCloseButton = true,
            isFirstConfiguration = false,
            enLinea = false,
            monitorSelected = ConfigurationItem.desdeBaseLocal("BASE 10"),
            savedConfiguration = ConfigurationItem.desdeBaseLocal("BASE 10"),
            macValue = "AA:BB:CC:DD:EE:FF",
            closeText = "Cerrar",
            onMonitorConfiguration = {},
            onScan = {},
            onError = {},
            onCloseButton = {},
            onContinueButton = { _, _, _ -> }
        )
    }
}
