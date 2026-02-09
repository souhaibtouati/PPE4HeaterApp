package com.touati.ppe4heaterapp.ui.deviceinfo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.touati.ppe4heaterapp.data.repository.KospelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DeviceInfoUiState(
    val deviceIp: String? = null,
    val deviceSerial: String? = null,
    val deviceVersion: String? = null
)

@HiltViewModel
class DeviceInfoViewModel @Inject constructor(
    private val repository: KospelRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(DeviceInfoUiState())
    val uiState: StateFlow<DeviceInfoUiState> = _uiState.asStateFlow()
    
    init {
        loadDeviceInfo()
    }
    
    private fun loadDeviceInfo() {
        viewModelScope.launch {
            val savedDevice = repository.getSavedDeviceInfo()
            _uiState.value = DeviceInfoUiState(
                deviceIp = savedDevice?.ip,
                deviceSerial = savedDevice?.serialNumber,
                deviceVersion = savedDevice?.firmwareVersion
            )
        }
    }
    
    fun disconnectDevice() {
        viewModelScope.launch {
            repository.disconnectDevice()
        }
    }
}
