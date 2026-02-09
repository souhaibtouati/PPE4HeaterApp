package com.touati.ppe4heaterapp.data.network

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Log
import com.touati.ppe4heaterapp.data.model.DiscoveredDevice
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * UDP discovery service for finding Kospel PPE4.M devices on the network.
 * The device sends a UDP broadcast to 255.255.255.255:20001 every ~5 seconds.
 * The payload is plain ASCII: KOSPEL:ppe4_[SERIAL]:[VERSION]
 * Example: KOSPEL:ppe4_00015844:1.5.0 (26 bytes)
 *
 * IMPORTANT: Some Android devices filter broadcast UDP for WiFi power saving.
 * A WifiManager.MulticastLock is acquired as a safety measure to ensure reception.
 */
@Singleton
class UdpDiscoveryService @Inject constructor(
    @ApplicationContext private val context: Context
) {
    
    companion object {
        private const val TAG = "UdpDiscovery"
        private const val UDP_PORT = 20001
        private const val BUFFER_SIZE = 1024
        private const val DEVICE_PREFIX = "KOSPEL:"
    }
    
    private val wifiManager: WifiManager by lazy {
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    }
    
    /**
     * Acquire a MulticastLock as a safety measure.
     * Although the device uses broadcast (255.255.255.255), not multicast,
     * some Android devices/ROMs filter broadcast UDP for power saving too.
     */
    private fun acquireMulticastLock(): WifiManager.MulticastLock {
        val lock = wifiManager.createMulticastLock("KospelUdpDiscovery")
        lock.setReferenceCounted(true)
        lock.acquire()
        Log.d(TAG, "MulticastLock acquired")
        return lock
    }
    
    /**
     * Discover devices by listening to UDP broadcasts.
     * @param timeoutMs How long to listen for broadcasts (default: 12 seconds — enough for 2 broadcast cycles)
     * @return List of discovered devices
     */
    suspend fun discoverDevices(timeoutMs: Long = 12000): List<DiscoveredDevice> = withContext(Dispatchers.IO) {
        val devices = mutableListOf<DiscoveredDevice>()
        var socket: DatagramSocket? = null
        var multicastLock: WifiManager.MulticastLock? = null
        
        try {
            // Acquire multicast lock BEFORE opening socket
            multicastLock = acquireMulticastLock()
            
            socket = DatagramSocket(null).apply {
                reuseAddress = true
                broadcast = true
                soTimeout = 3000 // 3 second receive timeout (device broadcasts every ~5s)
                bind(InetSocketAddress(UDP_PORT))
            }
            
            Log.d(TAG, "Listening for device broadcasts on port $UDP_PORT (timeout: ${timeoutMs}ms)...")
            val buffer = ByteArray(BUFFER_SIZE)
            
            val startTime = System.currentTimeMillis()
            while (System.currentTimeMillis() - startTime < timeoutMs) {
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket.receive(packet)
                    
                    val rawBytes = packet.data.copyOf(packet.length)
                    val rawString = String(rawBytes, Charsets.UTF_8).trim()
                    val senderIp = packet.address.hostAddress ?: ""
                    
                    Log.d(TAG, "Received from $senderIp (${packet.length} bytes): '$rawString'")
                    
                    val decoded = decodePayload(rawString)
                    Log.d(TAG, "Decoded: '$decoded'")
                    
                    if (decoded.startsWith(DEVICE_PREFIX)) {
                        val device = parseDeviceBroadcast(decoded, senderIp)
                        if (device != null && !devices.any { it.ip == device.ip }) {
                            devices.add(device)
                            Log.i(TAG, "Found device: ${device.ip} (S/N: ${device.serialNumber}, v${device.softwareVersion})")
                        }
                    }
                } catch (e: SocketTimeoutException) {
                    // Continue listening
                } catch (e: Exception) {
                    Log.e(TAG, "Error receiving packet: ${e.message}", e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in device discovery: ${e.message}", e)
        } finally {
            socket?.close()
            try {
                multicastLock?.release()
                Log.d(TAG, "MulticastLock released")
            } catch (e: Exception) {
                Log.e(TAG, "Error releasing MulticastLock: ${e.message}")
            }
        }
        
        Log.d(TAG, "Discovery complete. Found ${devices.size} device(s)")
        devices
    }
    
    /**
     * Decode the UDP payload.
     * The device sends plain ASCII (e.g. "KOSPEL:ppe4_00015844:1.5.0").
     * A hex-decode fallback is included in case of encoding variations.
     */
    private fun decodePayload(raw: String): String {
        // Case 1: Already decoded ASCII (starts with KOSPEL:)
        if (raw.startsWith(DEVICE_PREFIX)) return raw
        
        // Case 2: Hex-encoded ASCII string — the normal case
        // The payload is hex characters (0-9, a-f) representing ASCII bytes
        val hexCleaned = raw.trim().lowercase()
        if (hexCleaned.length % 2 == 0 && hexCleaned.all { it in '0'..'9' || it in 'a'..'f' }) {
            try {
                val decoded = hexCleaned.chunked(2)
                    .map { it.toInt(16).toByte() }
                    .toByteArray()
                    .toString(Charsets.UTF_8)
                if (decoded.startsWith(DEVICE_PREFIX)) return decoded
            } catch (e: Exception) {
                Log.e(TAG, "Hex decode failed: ${e.message}")
            }
        }
        
        return raw // Return as-is if nothing worked
    }
    
    /**
     * Parse device broadcast message
     * Format: KOSPEL:ppe4_[SERIAL]:[VERSION]
     * Example: KOSPEL:ppe4_00015844:1.5.0
     */
    private fun parseDeviceBroadcast(message: String, ip: String): DiscoveredDevice? {
        return try {
            val parts = message.split(":")
            if (parts.size < 3) return null
            
            val modelSerial = parts[1] // "ppe4_00015844"
            val version = parts[2].trim()     // "1.5.0"
            
            val serial = if (modelSerial.contains("_")) {
                modelSerial.split("_").getOrNull(1) ?: "unknown"
            } else {
                "unknown"
            }
            
            DiscoveredDevice(
                ip = ip,
                serialNumber = serial,
                softwareVersion = version,
                rawMessage = message
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing broadcast: ${e.message}")
            null
        }
    }
}
