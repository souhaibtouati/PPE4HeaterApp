package com.touati.ppe4heaterapp.data.model

/**
 * Discovered device from UDP broadcast
 */
data class DiscoveredDevice(
    val ip: String,
    val serialNumber: String,
    val softwareVersion: String,
    val rawMessage: String
)

/**
 * Device information from registers 1014-1021
 */
data class DeviceInfo(
    val firmwareVersion: String,
    val serialNumber: String,
    val modelName: String
)
