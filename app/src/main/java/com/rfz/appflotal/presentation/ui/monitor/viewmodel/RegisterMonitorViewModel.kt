package com.rfz.appflotal.presentation.ui.monitor.viewmodel

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rfz.appflotal.R
import com.rfz.appflotal.core.util.Commons.getCurrentDate
import com.rfz.appflotal.data.NetworkStatus
import com.rfz.appflotal.data.network.service.ApiResult
import com.rfz.appflotal.data.network.service.HombreCamionService
import com.rfz.appflotal.domain.bluetooth.BluetoothUseCase
import com.rfz.appflotal.domain.database.GetTasksUseCase
import com.rfz.appflotal.domain.tpms.ApiTpmsUseCase
import com.rfz.appflotal.domain.wifi.WifiUseCase
import com.rfz.appflotal.presentation.ui.utils.asyncResponseHelper
import com.rfz.appflotal.presentation.ui.utils.responseHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class RegisterMonitorMessage(@StringRes val message: Int) {
    EMPTY_MONITOR(R.string.ingrese_la_mac_del_monitor),
    EMPTY_CONFIGURATION(R.string.seleccione_tipo_monitor),
    REGISTERED(R.string.monitor_registrado_correctamente),
    UNKNOWN_ERROR(R.string.error_desconocido),
}

data class ConfigurationItem(
    val id: Int,
    val rawDescription: String,
    val tireCount: String
) {
    /** Ruedas totales del diagrama; 0 si la descripción no trae número. */
    val maxTires: Int get() = Regex("\\d+").find(tireCount)?.value?.toIntOrNull() ?: 0

    /** Armada con lo guardado en el teléfono; no tiene id del servidor y no se puede enviar. */
    val esLocal: Boolean get() = id == ID_LOCAL

    companion object {
        private const val ID_LOCAL = -1

        /** Convierte la base guardada en la BD ("BASE 10") para mostrarla sin el catálogo. */
        fun desdeBaseLocal(baseGuardada: String): ConfigurationItem? {
            val numero = baseGuardada.replace("BASE", "").trim()
            if (numero.isEmpty()) return null
            return ConfigurationItem(
                id = ID_LOCAL,
                rawDescription = numero,
                tireCount = numero.takeIf { it.all(Char::isDigit) }.orEmpty()
            )
        }
    }
}

data class MonitorConfigurationUiState(
    val mac: String = "",
    val configurationSelected: ConfigurationItem? = null,
    val isScanning: Boolean = false,
    /** Configuración que el monitor ya tiene guardada (null si aún no hay monitor). */
    val savedConfiguration: ConfigurationItem? = null,
    /** Sin conexión el diálogo solo muestra la configuración; guardarla requiere el servidor. */
    val enLinea: Boolean = true
)

@HiltViewModel
class RegisterMonitorViewModel @Inject constructor(
    private val apiTpmsUseCase: ApiTpmsUseCase,
    private val getTasksUseCase: GetTasksUseCase,
    private val bluetoothUseCase: BluetoothUseCase,
    private val wifiUseCase: WifiUseCase
) : ViewModel() {

    private var _configurationsList =
        MutableStateFlow<List<ConfigurationItem>>(emptyList())
    val configurationList = _configurationsList.asStateFlow()

    private var _registeredMonitorState = MutableStateFlow<ApiResult<Int>>(ApiResult.Loading)
    val registeredMonitorState = _registeredMonitorState.asStateFlow()

    private var _monitorConfigUiState = MutableStateFlow(MonitorConfigurationUiState())
    val monitorConfigUiState = _monitorConfigUiState.asStateFlow()

    // Solo se reintenta el catálogo si ya se pidió: no se descarga si nunca se abrió el diálogo.
    private var catalogoSolicitado = false
    private var cargaCatalogo: Job? = null
    private var cargaConfiguracion: Job? = null

    init {
        viewModelScope.launch {
            wifiUseCase().collect { estado ->
                val enLinea = estado == NetworkStatus.Connected
                _monitorConfigUiState.update { it.copy(enLinea = enLinea) }
                // Sin red el catálogo falla; al volver se pide de nuevo para habilitar el cambio.
                if (enLinea && catalogoSolicitado) loadConfigurationsIfEmpty()
            }
        }
    }

    fun loadConfigurationsIfEmpty() {
        catalogoSolicitado = true
        if (_configurationsList.value.isEmpty()) loadConfigurations()
    }

    private fun loadConfigurations() {
        if (cargaCatalogo?.isActive == true) return
        cargaCatalogo = viewModelScope.launch {
            val response = apiTpmsUseCase.doGetConfigurations()
            responseHelper(response = response) { result ->
                if (result != null) {
                    val products = result
                        .filterNot { it.idConfiguration == 2 }
                        .map {
                            val count = it.fldDescription
                                .replace("TALON", "", ignoreCase = true)
                                .replace("BASE", "", ignoreCase = true)
                                .trim()
                            ConfigurationItem(
                                id = it.idConfiguration,
                                rawDescription = it.fldDescription,
                                tireCount = count
                            )
                        }
                    _configurationsList.value = products
                }
            }
        }
    }

    private fun readBleScanData() {
        viewModelScope.launch {
            bluetoothUseCase.scannedDevices().collect { data ->
                if (data != null) {
                    _monitorConfigUiState.update { currentUiState ->
                        currentUiState.copy(
                            mac = data.address,
                            isScanning = false
                        )
                    }
                }
            }
        }
    }

    fun registerMonitor(
        idMonitor: Int = 0,
        mac: String,
        configurationSelected: ConfigurationItem?,
        context: Context,
        numTires: Int? = null
    ) {
        _registeredMonitorState.value = ApiResult.Loading

        _monitorConfigUiState.update { currentUiState ->
            currentUiState.copy(configurationSelected = configurationSelected)
        }

        if (configurationSelected == null) {
            _registeredMonitorState.value =
                ApiResult.Error(message = context.getString(RegisterMonitorMessage.EMPTY_CONFIGURATION.message))
            return
        }

        viewModelScope.launch {
            submitMonitorConfiguration(
                idMonitor = idMonitor,
                mac = mac,
                configurationSelected = configurationSelected,
                // Sin selector (fuera del wizard) se envía 0.
                numTires = resolveNumTires(numTires, configurationSelected),
                context = context,
                notifySuccess = true,
                // Siempre: sin MAC el servicio debe cerrar la conexión del monitor anterior.
                restartBleOnSuccess = true,
                onResult = { _registeredMonitorState.value = it }
            )
        }
    }

    private suspend fun submitMonitorConfiguration(
        idMonitor: Int,
        mac: String,
        configurationSelected: ConfigurationItem,
        numTires: Int,
        context: Context,
        notifySuccess: Boolean,
        restartBleOnSuccess: Boolean,
        onResult: (ApiResult<Int>) -> Unit
    ) {
        val userData = getTasksUseCase().first { it.isNotEmpty() }[0]

        val response = apiTpmsUseCase.doPostCrudMonitor(
            idMonitor = idMonitor,
            fldMac = mac,
            fldDate = getCurrentDate(),
            idVehicle = userData.idVehicle,
            idConfiguration = configurationSelected.id,
            numTires = numTires
        )

        asyncResponseHelper(
            response = response,
            onError = {
                onResult(ApiResult.Error(message = context.getString(RegisterMonitorMessage.UNKNOWN_ERROR.message)))
            }
        ) { result ->
            if (!result.isNullOrEmpty()) {
                val fields = result[0].message.split(":")
                if (fields.size == 2 && !fields.contains("error")) {
                    val newIdMonitor = fields[1].trim().toIntOrNull()
                    if (newIdMonitor != null) {
                        val baseConfig = if (configurationSelected.tireCount.isNotEmpty()) {
                            "BASE ${configurationSelected.tireCount}"
                        } else {
                            configurationSelected.rawDescription
                        }

                        updateMonitorDataDB(
                            newIdMonitor,
                            mac,
                            baseConfig,
                            userData.idUser
                        )
                        if (notifySuccess) {
                            showAlert(context, message = RegisterMonitorMessage.REGISTERED.message)
                        }
                        if (restartBleOnSuccess) {
                            onRestartBleConnection(context)
                        }

                        onResult(ApiResult.Success(data = newIdMonitor))
                    } else {
                        onResult(
                            ApiResult.Error(
                                message = context.getString(R.string.no_se_ha_asignado_ningun_monitor)
                            )
                        )
                    }
                } else {
                    onResult(ApiResult.Error(message = result[0].message))
                }
            } else {
                onResult(ApiResult.Error(message = context.getString(RegisterMonitorMessage.UNKNOWN_ERROR.message)))
            }
        }
    }

    private fun resolveNumTires(requested: Int?, configuration: ConfigurationItem): Int {
        if (requested == null) return 0
        val max = configuration.maxTires
        return if (max > 0) requested.coerceIn(1, max) else requested
    }

    fun updateMonitorConfiguration(config: ConfigurationItem?) {
        _monitorConfigUiState.update { currentUiState ->
            currentUiState.copy(
                configurationSelected = config
            )
        }
    }

    fun startScan() {
        _monitorConfigUiState.update { currentUiState ->
            currentUiState.copy(
                isScanning = true
            )
        }
        bluetoothUseCase.startScan()
        readBleScanData()
    }

    fun stopScan() {
        _monitorConfigUiState.update { currentUiState ->
            currentUiState.copy(
                isScanning = false
            )
        }
        bluetoothUseCase.stopScan()
    }

    fun getMonitorConfiguration() {
        cargaConfiguracion?.cancel()
        cargaConfiguracion = viewModelScope.launch {
            val values = getTasksUseCase().first { it.isNotEmpty() }[0]
            // Primero lo guardado en el teléfono: sin red el catálogo no llega y el diálogo
            // quedaría vacío.
            val local = ConfigurationItem.desdeBaseLocal(values.baseConfiguration)
            _monitorConfigUiState.update { currentUiState ->
                currentUiState.copy(
                    mac = values.monitorMac,
                    configurationSelected = local,
                    savedConfiguration = local
                )
            }
            if (local == null) return@launch

            // El catálogo puede seguir descargándose (o esperar a que vuelva la red): hay que
            // esperarlo, o la búsqueda se hace contra una lista vacía y no preselecciona.
            val baseNum = local.rawDescription
            val configSelected = configurationList.first { it.isNotEmpty() }.find { item ->
                item.tireCount == baseNum || item.rawDescription.contains(baseNum)
            }

            _monitorConfigUiState.update { currentUiState ->
                currentUiState.copy(
                    // Respeta lo que el usuario ya haya elegido mientras llegaba el catálogo.
                    configurationSelected = currentUiState.configurationSelected
                        ?.takeUnless { it.esLocal } ?: configSelected,
                    savedConfiguration = configSelected
                )
            }
        }
    }

    fun clearMonitorRegistrationData() {
        _registeredMonitorState.value = ApiResult.Loading
    }

    fun clearMonitorConfiguration() {
        cargaConfiguracion?.cancel()
        _monitorConfigUiState.update { MonitorConfigurationUiState(enLinea = it.enLinea) }
    }

    // suspend: el reinicio BLE lee la MAC de la BD, así que debe esperar a que se guarde.
    private suspend fun updateMonitorDataDB(
        idMonitor: Int,
        mac: String,
        baseConfiguration: String,
        idUser: Int
    ) {
        getTasksUseCase.updateMonitor(idMonitor, mac, baseConfiguration, idUser)
    }

    private fun showAlert(ctx: Context, message: Int? = null, strMessage: String? = null) {
        if (message != null) {
            Toast.makeText(ctx, ctx.getString(message), Toast.LENGTH_LONG).show()
        }

        if (strMessage != null) {
            Toast.makeText(ctx, strMessage, Toast.LENGTH_LONG).show()
        }
    }

    fun onRestartBleConnection(context: Context) {
        ContextCompat.startForegroundService(
            context,
            Intent(context, HombreCamionService::class.java).setAction("ACTION_RESTART")
        )
    }
}
