package com.touati.ppe4heaterapp.ui.discovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.touati.ppe4heaterapp.data.model.DiscoveredDevice
import com.touati.ppe4heaterapp.data.repository.KospelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DiscoveryUiState(
    val isScanning: Boolean = false,
    val devices: List<DiscoveredDevice> = emptyList(),
    val error: String? = null,
    val showManualIpDialog: Boolean = false,
    val hasSavedDevice: Boolean = false,
    val savedDeviceIp: String? = null
)

@HiltViewModel
class DiscoveryViewModel @Inject constructor(
    private val repository: KospelRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(DiscoveryUiState())
    val uiState: StateFlow<DiscoveryUiState> = _uiState.asStateFlow()
    
    private var discoveryJob: Job? = null
    
    init {
        checkForSavedDevice()
    }
    
    /**
     * Check if there's a saved device
     */
    private fun checkForSavedDevice() {
        val hasSaved = repository.hasSavedDevice()
        val savedIp = repository.getSavedDeviceIp()
        _uiState.update { it.copy(hasSavedDevice = hasSaved, savedDeviceIp = savedIp) }
    }
    
    /**
     * Start device discovery
     */
    fun startDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, error = null, devices = emptyList()) }
            
            val result = repository.discoverDevices(timeoutMs = 12000) // 12s to catch UDP broadcast (every ~5s)
            
            result.fold(
                onSuccess = { devices ->
                    _uiState.update { 
                        it.copy(
                            isScanning = false,
                            devices = devices,
                            error = if (devices.isEmpty()) "No devices found" else null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { 
                        it.copy(
                            isScanning = false,
                            error = error.message ?: "Discovery failed"
                        )
                    }
                }
            )
        }
    }
    
    /**
     * Cancel ongoing discovery
     */
    fun cancelDiscovery() {
        discoveryJob?.cancel()
        _uiState.update { it.copy(isScanning = false) }
    }
    
    /**
     * Connect to a discovered device
     */
    fun connectToDevice(device: DiscoveredDevice) {
        repository.connectToDevice(device.ip, device.serialNumber, device.softwareVersion)
    }
    
    /**
     * Connect to saved device
     */
    fun connectToSavedDevice() {
        repository.restoreSavedDevice()
    }
    
    /**
     * Connect to device by manual IP
     */
    fun connectToManualIp(ip: String) {
        if (ip.isBlank()) {
            _uiState.update { it.copy(error = "IP address cannot be empty") }
            return
        }
        repository.connectToDevice(ip.trim())
        _uiState.update { it.copy(showManualIpDialog = false) }
    }
    
    /**
     * Show manual IP dialog
     */
    fun showManualIpDialog() {
        _uiState.update { it.copy(showManualIpDialog = true) }
    }
    
    /**
     * Hide manual IP dialog
     */
    fun hideManualIpDialog() {
        _uiState.update { it.copy(showManualIpDialog = false) }
    }
    
    /**
     * Clear error message
     */
    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
