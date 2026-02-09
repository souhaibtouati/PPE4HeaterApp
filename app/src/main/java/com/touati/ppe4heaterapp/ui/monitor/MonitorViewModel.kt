package com.touati.ppe4heaterapp.ui.monitor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.touati.ppe4heaterapp.data.model.*
import com.touati.ppe4heaterapp.data.repository.KospelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MonitorUiState(
    val liveData: LiveData? = null,
    val temperatureSettings: TemperatureSettings? = null,
    val temperatureLimits: TemperatureLimits? = null,
    val energyTotals: EnergyTotals? = null,
    val waterTotals: WaterTotals? = null,
    val deviceIp: String? = null,
    val deviceSerial: String? = null,
    val deviceVersion: String? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val isSettingTemperature: Boolean = false,
    val isSettingPower: Boolean = false,
    val lastRefreshTime: Long = 0L
) {
    // Convenience properties
    val hasErrors: Boolean get() = liveData?.hasErrors == true
    val isPowerLimited: Boolean get() = liveData?.isPowerLimited == true
    val isTemperatureLocked: Boolean get() = liveData?.isTemperatureLocked == true
    val isHeating: Boolean get() = liveData?.isHeating == true
    val deviceErrors: List<String> get() = liveData?.errors?.allErrors ?: emptyList()
    
    // Temperature bounds from limits or fallback to defaults
    val minTemp: Double get() = temperatureLimits?.minTemp ?: TemperatureSettings.MIN_TEMP
    val maxTemp: Double get() = temperatureLimits?.maxTemp ?: TemperatureSettings.MAX_TEMP
}

@HiltViewModel
class MonitorViewModel @Inject constructor(
    private val repository: KospelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MonitorUiState())
    val uiState: StateFlow<MonitorUiState> = _uiState.asStateFlow()

    private var refreshJob: Job? = null
    private var isPollingStarted = false

    init {
        loadInitialData()
    }

    /**
     * Start auto-refresh polling. Should be called after UI is ready.
     */
    fun startPolling() {
        if (isPollingStarted) return
        isPollingStarted = true
        startAutoRefresh()
    }

    /**
     * Load temperature limits and initial energy/water data at startup
     */
    private fun loadInitialData() {
        viewModelScope.launch {
            val limitsResult = repository.getTemperatureLimits()
            val deviceInfo = repository.getSavedDeviceInfo()
            val energyResult = repository.getEnergyTotals()
            val waterResult = repository.getWaterTotals()
            
            _uiState.update { state ->
                state.copy(
                    temperatureLimits = limitsResult.getOrNull(),
                    deviceIp = deviceInfo?.ip,
                    deviceSerial = deviceInfo?.serialNumber,
                    deviceVersion = deviceInfo?.firmwareVersion,
                    energyTotals = energyResult.getOrNull(),
                    waterTotals = waterResult.getOrNull()
                )
            }
        }
    }

    private fun startAutoRefresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            while (true) {
                refreshData()
                delay(5_000) // 5 seconds as recommended by API docs
            }
        }
    }

    private suspend fun refreshData() {
        try {
            // Primary polling - live data and settings every 5 seconds
            val liveResult = repository.getLiveData()
            val tempResult = repository.getTemperatureSettings()

            _uiState.update { state ->
                state.copy(
                    liveData = liveResult.getOrNull() ?: state.liveData,
                    temperatureSettings = tempResult.getOrNull() ?: state.temperatureSettings,
                    isLoading = false,
                    isRefreshing = false,
                    error = if (liveResult.isFailure && state.liveData == null)
                        liveResult.exceptionOrNull()?.message else null,
                    lastRefreshTime = System.currentTimeMillis()
                )
            }
        } catch (e: Exception) {
            _uiState.update { it.copy(isLoading = false, isRefreshing = false, error = e.message) }
        }
    }

    /**
     * Refresh all data including energy/water totals (called less frequently or on demand)
     */
    fun forceRefresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            
            try {
                val liveResult = repository.getLiveData()
                val tempResult = repository.getTemperatureSettings()
                val energyResult = repository.getEnergyTotals()
                val waterResult = repository.getWaterTotals()

                _uiState.update { state ->
                    state.copy(
                        liveData = liveResult.getOrNull() ?: state.liveData,
                        temperatureSettings = tempResult.getOrNull() ?: state.temperatureSettings,
                        energyTotals = energyResult.getOrNull() ?: state.energyTotals,
                        waterTotals = waterResult.getOrNull() ?: state.waterTotals,
                        isLoading = false,
                        isRefreshing = false,
                        error = null,
                        lastRefreshTime = System.currentTimeMillis()
                    )
                }

                // Save consumption snapshot
                val energy = energyResult.getOrNull()
                val water = waterResult.getOrNull()
                if (energy != null && water != null) {
                    repository.saveConsumptionSnapshot(energy, water)
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, isRefreshing = false, error = e.message) }
            }
        }
    }

    fun setTargetTemperature(celsius: Double) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSettingTemperature = true) }
            val result = repository.setTargetTemperature(celsius)
            if (result.isSuccess) {
                val tempResult = repository.getTemperatureSettings()
                _uiState.update { state ->
                    state.copy(
                        temperatureSettings = tempResult.getOrNull() ?: state.temperatureSettings,
                        isSettingTemperature = false
                    )
                }
            } else {
                _uiState.update { it.copy(isSettingTemperature = false, error = result.exceptionOrNull()?.message) }
            }
        }
    }

    fun incrementTemperature() {
        val current = _uiState.value.temperatureSettings?.targetTemperature ?: return
        val max = _uiState.value.maxTemp
        val newTemp = (current + TemperatureSettings.TEMP_STEP).coerceAtMost(max)
        setTargetTemperature(newTemp)
    }

    fun decrementTemperature() {
        val current = _uiState.value.temperatureSettings?.targetTemperature ?: return
        val min = _uiState.value.minTemp
        val newTemp = (current - TemperatureSettings.TEMP_STEP).coerceAtLeast(min)
        setTargetTemperature(newTemp)
    }
    
    /**
     * Select a temperature profile (1-3)
     */
    fun selectProfile(profileNumber: Int) {
        val settings = _uiState.value.temperatureSettings ?: return
        val profileTemp = settings.getProfileTemp(profileNumber)
        setTargetTemperature(profileTemp)
    }
    
    /**
     * Set a profile temperature (1-3)
     */
    fun setProfileTemperature(profileNumber: Int, celsius: Double) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSettingTemperature = true) }
            val result = repository.setProfileTemperature(profileNumber, celsius)
            if (result.isSuccess) {
                val tempResult = repository.getTemperatureSettings()
                _uiState.update { state ->
                    state.copy(
                        temperatureSettings = tempResult.getOrNull() ?: state.temperatureSettings,
                        isSettingTemperature = false
                    )
                }
            } else {
                _uiState.update { it.copy(isSettingTemperature = false, error = result.exceptionOrNull()?.message) }
            }
        }
    }

    fun setSelectedPower(watts: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSettingPower = true) }
            val result = repository.setSelectedPower(watts)
            if (result.isSuccess) {
                val liveResult = repository.getLiveData()
                _uiState.update { state ->
                    state.copy(
                        liveData = liveResult.getOrNull() ?: state.liveData,
                        isSettingPower = false
                    )
                }
            } else {
                _uiState.update { it.copy(isSettingPower = false) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        refreshJob?.cancel()
    }
}
