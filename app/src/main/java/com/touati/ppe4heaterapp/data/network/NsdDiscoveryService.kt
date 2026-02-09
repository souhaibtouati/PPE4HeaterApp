package com.touati.ppe4heaterapp.data.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import com.touati.ppe4heaterapp.data.model.DiscoveredDevice
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * mDNS/NSD discovery service for finding Kospel PPE4.M devices on the network
 * Uses Android's NsdManager for multicast DNS service discovery
 */
@Singleton
class NsdDiscoveryService @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "NsdDiscovery"
        
        // Common mDNS service types to search for
        private val SERVICE_TYPES = listOf(
            "_http._tcp.",           // Standard HTTP service
            "_kospel._tcp.",         // Possible Kospel-specific service
            "_ppe4._tcp."            // Possible PPE4-specific service
        )
        
        // Kospel device identifiers
        private const val KOSPEL_IDENTIFIER = "kospel"
        private const val PPE4_IDENTIFIER = "ppe4"
    }
    
    private val nsdManager: NsdManager by lazy {
        context.getSystemService(Context.NSD_SERVICE) as NsdManager
    }
    
    /**
     * Discover devices using mDNS/NSD
     * @param timeoutMs How long to search for devices (default: 10 seconds)
     * @return List of discovered devices
     */
    suspend fun discoverDevices(timeoutMs: Long = 10000): List<DiscoveredDevice> = withContext(Dispatchers.IO) {
        val devices = mutableListOf<DiscoveredDevice>()
        val discoveredIps = mutableSetOf<String>()
        
        Log.d(TAG, "Starting mDNS discovery...")
        
        // Try each service type
        for (serviceType in SERVICE_TYPES) {
            try {
                val foundDevices = discoverServiceType(serviceType, timeoutMs / SERVICE_TYPES.size)
                foundDevices.forEach { device ->
                    if (device.ip !in discoveredIps) {
                        discoveredIps.add(device.ip)
                        devices.add(device)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error discovering $serviceType: ${e.message}")
            }
        }
        
        // If no mDNS services found, try network scan fallback
        if (devices.isEmpty()) {
            Log.d(TAG, "No mDNS services found, trying network scan...")
            val scannedDevices = scanLocalNetwork()
            devices.addAll(scannedDevices)
        }
        
        Log.d(TAG, "mDNS discovery complete. Found ${devices.size} device(s)")
        devices
    }
    
    /**
     * Discover a specific service type
     */
    private suspend fun discoverServiceType(serviceType: String, timeoutMs: Long): List<DiscoveredDevice> {
        val devices = mutableListOf<DiscoveredDevice>()
        
        return withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine { continuation ->
                val discoveryListener = object : NsdManager.DiscoveryListener {
                    override fun onDiscoveryStarted(regType: String) {
                        Log.d(TAG, "Discovery started for $regType")
                    }
                    
                    override fun onServiceFound(service: NsdServiceInfo) {
                        Log.d(TAG, "Service found: ${service.serviceName} (${service.serviceType})")
                        
                        // Check if it's a Kospel device
                        val serviceName = service.serviceName.lowercase()
                        if (serviceName.contains(KOSPEL_IDENTIFIER) || 
                            serviceName.contains(PPE4_IDENTIFIER) ||
                            service.serviceType.contains(KOSPEL_IDENTIFIER) ||
                            service.serviceType.contains(PPE4_IDENTIFIER)) {
                            
                            // Resolve the service to get IP
                            resolveService(service) { resolvedDevice ->
                                if (resolvedDevice != null) {
                                    synchronized(devices) {
                                        devices.add(resolvedDevice)
                                    }
                                }
                            }
                        }
                    }
                    
                    override fun onServiceLost(service: NsdServiceInfo) {
                        Log.d(TAG, "Service lost: ${service.serviceName}")
                    }
                    
                    override fun onDiscoveryStopped(serviceType: String) {
                        Log.d(TAG, "Discovery stopped for $serviceType")
                        if (continuation.isActive) {
                            continuation.resume(devices)
                        }
                    }
                    
                    override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                        Log.e(TAG, "Discovery start failed for $serviceType: $errorCode")
                        if (continuation.isActive) {
                            continuation.resume(devices)
                        }
                    }
                    
                    override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                        Log.e(TAG, "Discovery stop failed for $serviceType: $errorCode")
                    }
                }
                
                try {
                    nsdManager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
                    
                    continuation.invokeOnCancellation {
                        try {
                            nsdManager.stopServiceDiscovery(discoveryListener)
                        } catch (e: Exception) {
                            Log.e(TAG, "Error stopping discovery: ${e.message}")
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error starting discovery: ${e.message}")
                    if (continuation.isActive) {
                        continuation.resume(devices)
                    }
                }
            }
        } ?: devices
    }
    
    /**
     * Resolve a service to get its IP address
     */
    private fun resolveService(service: NsdServiceInfo, callback: (DiscoveredDevice?) -> Unit) {
        try {
            nsdManager.resolveService(service, object : NsdManager.ResolveListener {
                override fun onServiceResolved(resolvedService: NsdServiceInfo) {
                    val ip = resolvedService.host?.hostAddress ?: return callback(null)
                    val name = resolvedService.serviceName
                    
                    Log.d(TAG, "Resolved service: $name at $ip")
                    
                    // Parse serial from service name (format: ppe4_123456 or similar)
                    val serial = extractSerial(name)
                    
                    callback(DiscoveredDevice(
                        ip = ip,
                        serialNumber = serial,
                        softwareVersion = "unknown",
                        rawMessage = "mDNS:$name"
                    ))
                }
                
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                    Log.e(TAG, "Resolve failed for ${serviceInfo.serviceName}: $errorCode")
                    callback(null)
                }
            })
        } catch (e: Exception) {
            Log.e(TAG, "Error resolving service: ${e.message}")
            callback(null)
        }
    }
    
    /**
     * Extract serial number from service name
     */
    private fun extractSerial(serviceName: String): String {
        // Try to extract serial from formats like "ppe4_123456" or "kospel-123456"
        val patterns = listOf(
            Regex("ppe4[_-]?(\\w+)", RegexOption.IGNORE_CASE),
            Regex("kospel[_-]?(\\w+)", RegexOption.IGNORE_CASE),
            Regex("(\\d{6,})")
        )
        
        for (pattern in patterns) {
            val match = pattern.find(serviceName)
            if (match != null) {
                return match.groupValues.getOrNull(1) ?: match.value
            }
        }
        
        return serviceName
    }
    
    /**
     * Fallback: Scan local network for Kospel devices by probing HTTP endpoints
     * Uses a 10-second timeout and stops immediately when a device is found
     */
    private suspend fun scanLocalNetwork(): List<DiscoveredDevice> = withContext(Dispatchers.IO) {
        val devices = mutableListOf<DiscoveredDevice>()
        
        try {
            val localIp = getLocalIpAddress()
            if (localIp == null) {
                Log.w(TAG, "Could not determine local IP address")
                return@withContext devices
            }
            
            Log.d(TAG, "Local IP: $localIp, scanning subnet...")
            
            // Extract subnet (e.g., "192.168.1" from "192.168.1.100")
            val subnet = localIp.substringBeforeLast(".")
            
            // Use coroutineScope with timeout to limit scan duration
            withTimeoutOrNull(10_000) {
                // Scan common IP ranges in parallel batches
                val scanRanges = listOf(
                    1..50,
                    51..100,
                    101..150,
                    151..200,
                    201..254
                )
                
                for (range in scanRanges) {
                    val foundDevices = scanIpRange(subnet, range)
                    devices.addAll(foundDevices)
                    
                    // Stop immediately if we found a device
                    if (devices.isNotEmpty()) {
                        Log.d(TAG, "Device found, stopping network scan early")
                        break
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error scanning network: ${e.message}")
        }
        
        devices
    }
    
    /**
     * Scan a range of IP addresses for Kospel devices
     * Returns immediately when first device is found
     */
    private suspend fun scanIpRange(subnet: String, range: IntRange): List<DiscoveredDevice> = withContext(Dispatchers.IO) {
        val devices = mutableListOf<DiscoveredDevice>()
        
        for (i in range) {
            // Check for cancellation
            if (!isActive) {
                Log.d(TAG, "Scan cancelled")
                break
            }
            
            val ip = "$subnet.$i"
            val device = probeKospelDevice(ip)
            if (device != null) {
                Log.i(TAG, "Found Kospel device at $ip")
                devices.add(device)
                // Stop scanning immediately after finding a device
                break
            }
        }
        
        devices
    }
    
    /**
     * Check if an IP hosts a Kospel device by probing the API and validating response
     * Returns device info if found, null otherwise
     */
    private fun probeKospelDevice(ip: String): DiscoveredDevice? {
        return try {
            val url = URL("http://$ip/api/1128/25")
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 300  // 300ms timeout per IP
            connection.readTimeout = 300
            connection.requestMethod = "GET"
            
            if (connection.responseCode != 200) {
                connection.disconnect()
                return null
            }
            
            // Read response body
            val response = connection.inputStream.bufferedReader().use { it.readText() }
            connection.disconnect()
            
            // Validate it's a Kospel device by checking for expected JSON structure
            // Expected format: {"ver":"1.0","status":"OK","status_value":"0","res":{"1128":...,"1134":...}}
            if (!response.contains("\"status\"") || !response.contains("\"res\"")) {
                return null
            }
            
            // Must contain Kospel-specific register keys (1128 for status, 1134 for inlet temp)
            if (!response.contains("\"1128\"") || !response.contains("\"1134\"")) {
                return null
            }
            
            // Must have "OK" status
            if (!response.contains("\"OK\"")) {
                return null
            }
            
            Log.i(TAG, "Validated Kospel device at $ip")
            
            DiscoveredDevice(
                ip = ip,
                serialNumber = "unknown",
                softwareVersion = "unknown",
                rawMessage = "NetworkScan:$ip"
            )
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Check if an IP hosts a Kospel device by probing the API
     */
    private fun isKospelDevice(ip: String): Boolean {
        return probeKospelDevice(ip) != null
    }
    
    /**
     * Get the local IP address of the device
     */
    private fun getLocalIpAddress(): String? {
        try {
            val interfaces = java.net.NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                val addresses = iface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val addr = addresses.nextElement()
                    if (!addr.isLoopbackAddress && addr is java.net.Inet4Address) {
                        return addr.hostAddress
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting local IP: ${e.message}")
        }
        return null
    }
}
