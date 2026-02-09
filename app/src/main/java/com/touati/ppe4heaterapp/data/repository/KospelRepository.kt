package com.touati.ppe4heaterapp.data.repository

import android.util.Log
import com.squareup.moshi.Moshi
import com.touati.ppe4heaterapp.data.local.PreferencesManager
import com.touati.ppe4heaterapp.data.local.dao.ConsumptionDao
import com.touati.ppe4heaterapp.data.local.entity.ConsumptionSnapshot
import com.touati.ppe4heaterapp.data.local.entity.DailyEnergyEntity
import com.touati.ppe4heaterapp.data.local.entity.DailyWaterEntity
import com.touati.ppe4heaterapp.data.model.*
import com.touati.ppe4heaterapp.data.network.KospelApiService
import com.touati.ppe4heaterapp.data.network.UdpDiscoveryService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

data class SavedDeviceInfo(
    val ip: String,
    val serialNumber: String?,
    val firmwareVersion: String?
)

@Singleton
class KospelRepository @Inject constructor(
    private val udpDiscoveryService: UdpDiscoveryService,
    private val moshi: Moshi,
    private val okHttpClient: OkHttpClient,
    private val preferencesManager: PreferencesManager,
    private val consumptionDao: ConsumptionDao
) {
    companion object {
        private const val TAG = "KospelRepository"
        private val DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        private const val WRITE_DELAY_MS = 200L
    }
    
    private var currentDeviceIp: String? = null
    private var apiService: KospelApiService? = null
    
    // Request serialization - prevent overlapping GET requests
    private val requestMutex = Mutex()
    
    // Cached temperature limits (fetched once at startup)
    private var cachedTempLimits: TemperatureLimits? = null
    
    // Cached current settings (for write operations)
    private var cachedSettings: TemperatureSettings? = null
    
    // --- Discovery & Connection ---
    
    /**
     * Discover devices by listening for UDP broadcasts on port 20001.
     * Device broadcasts to 255.255.255.255 every ~5 seconds.
     * Payload format: KOSPEL:ppe4_[SERIAL]:[VERSION]
     * Example: KOSPEL:ppe4_00015844:1.5.0
     */
    suspend fun discoverDevices(timeoutMs: Long = 12000): Result<List<DiscoveredDevice>> {
        return try {
            Log.d(TAG, "Starting UDP broadcast discovery...")
            val devices = udpDiscoveryService.discoverDevices(timeoutMs)
            Log.d(TAG, "Discovery complete. Found ${devices.size} device(s)")
            Result.success(devices)
        } catch (e: Exception) {
            Log.e(TAG, "Discovery failed: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    fun connectToDevice(ip: String, serialNumber: String? = null, version: String? = null) {
        currentDeviceIp = ip
        apiService = createApiService(ip)
        preferencesManager.saveDevice(ip, serialNumber, version)
        cachedTempLimits = null
        cachedSettings = null
    }
    
    fun getSavedDeviceIp(): String? = preferencesManager.getSavedDeviceIp()
    fun hasSavedDevice(): Boolean = preferencesManager.hasSavedDevice()
    
    fun restoreSavedDevice() {
        val ip = preferencesManager.getSavedDeviceIp()
        val serial = preferencesManager.getSavedDeviceSerial()
        val version = preferencesManager.getSavedDeviceVersion()
        if (ip != null) {
            connectToDevice(ip, serial, version)
        }
    }
    
    fun disconnectDevice() {
        currentDeviceIp = null
        apiService = null
        cachedTempLimits = null
        cachedSettings = null
        preferencesManager.clearSavedDevice()
    }
    
    suspend fun getSavedDeviceInfo(): SavedDeviceInfo? = withContext(Dispatchers.IO) {
        preferencesManager.getSavedDeviceIp()?.let { ip ->
            SavedDeviceInfo(ip, preferencesManager.getSavedDeviceSerial(), preferencesManager.getSavedDeviceVersion())
        }
    }
    
    fun getCurrentDeviceIp(): String? = currentDeviceIp
    fun isConnected(): Boolean = currentDeviceIp != null && apiService != null
    
    private fun createApiService(ip: String): KospelApiService {
        return Retrofit.Builder()
            .baseUrl("http://$ip/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(KospelApiService::class.java)
    }
    
    // --- Temperature Limits ---
    
    suspend fun getTemperatureLimits(): Result<TemperatureLimits> = withContext(Dispatchers.IO) {
        try {
            // Return cached if available
            cachedTempLimits?.let { return@withContext Result.success(it) }
            
            val service = apiService ?: return@withContext Result.failure(Exception("Not connected"))
            val response = service.getTemperatureLimits()
            
            if (response.status == "OK" && response.registers != null) {
                val limits = TemperatureLimits.fromRegisters(response.registers)
                cachedTempLimits = limits
                Result.success(limits)
            } else {
                Result.failure(Exception("API error: ${response.status}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get temperature limits: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    // --- Live Data ---
    
    suspend fun getLiveData(): Result<LiveData> = withContext(Dispatchers.IO) {
        requestMutex.withLock {
            try {
                val service = apiService ?: return@withContext Result.failure(Exception("Not connected"))
                val response = service.getLiveData()
                if (response.status == "OK" && response.registers != null) {
                    Result.success(LiveData.fromRegisters(response.registers))
                } else {
                    Result.failure(Exception("API error: ${response.status}"))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to get live data: ${e.message}", e)
                Result.failure(e)
            }
        }
    }
    
    // --- Temperature Settings ---
    
    suspend fun getTemperatureSettings(): Result<TemperatureSettings> = withContext(Dispatchers.IO) {
        requestMutex.withLock {
            try {
                val service = apiService ?: return@withContext Result.failure(Exception("Not connected"))
                val response = service.getTemperatureSettings()
                if (response.status == "OK" && response.registers != null) {
                    val settings = TemperatureSettings.fromRegisters(response.registers)
                    cachedSettings = settings
                    Result.success(settings)
                } else {
                    Result.failure(Exception("API error: ${response.status}"))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to get temperature settings: ${e.message}", e)
                Result.failure(e)
            }
        }
    }
    
    /**
     * Set target temperature.
     * Following the official app pattern: write all 5 registers together, then wait 200ms
     */
    suspend fun setTargetTemperature(celsius: Double): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val service = apiService ?: return@withContext Result.failure(Exception("Not connected"))
            
            // Validate against limits
            val limits = cachedTempLimits ?: getTemperatureLimits().getOrNull()
            if (limits != null && !limits.isValidTemperature(celsius)) {
                return@withContext Result.failure(Exception("Temperature out of range (${limits.minTemp}-${limits.maxTemp}°C)"))
            }
            
            // Get current settings to preserve other values
            val currentSettings = cachedSettings ?: getTemperatureSettings().getOrNull()
                ?: return@withContext Result.failure(Exception("Cannot read current settings"))
            
            // Create write request with updated target
            val writeRequest = TemperatureWriteRequest.fromSettingsWithNewTarget(currentSettings, celsius)
            
            // Write all 5 registers together
            val response = service.writeRegisters(writeRequest.toRegisterMap())
            
            if (response.status == "OK") {
                // Wait for firmware to apply
                delay(WRITE_DELAY_MS)
                // Update cache
                cachedSettings = currentSettings.copy(targetTemperature = celsius)
                Result.success(Unit)
            } else {
                Result.failure(Exception("API error: ${response.status}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set temperature: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Set profile temperature (1-3)
     */
    suspend fun setProfileTemperature(profileNumber: Int, celsius: Double): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val service = apiService ?: return@withContext Result.failure(Exception("Not connected"))
            if (profileNumber !in 1..3) return@withContext Result.failure(Exception("Invalid profile number"))
            
            // Validate against limits
            val limits = cachedTempLimits ?: getTemperatureLimits().getOrNull()
            if (limits != null && !limits.isValidTemperature(celsius)) {
                return@withContext Result.failure(Exception("Temperature out of range"))
            }
            
            // Get current settings
            val currentSettings = cachedSettings ?: getTemperatureSettings().getOrNull()
                ?: return@withContext Result.failure(Exception("Cannot read current settings"))
            
            // Create write request with updated profile
            val writeRequest = TemperatureWriteRequest.fromSettingsWithNewProfile(currentSettings, profileNumber, celsius)
            
            val response = service.writeRegisters(writeRequest.toRegisterMap())
            
            if (response.status == "OK") {
                delay(WRITE_DELAY_MS)
                // Update cache
                cachedSettings = when (profileNumber) {
                    1 -> currentSettings.copy(profile1Temp = celsius)
                    2 -> currentSettings.copy(profile2Temp = celsius)
                    3 -> currentSettings.copy(profile3Temp = celsius)
                    else -> currentSettings
                }
                Result.success(Unit)
            } else {
                Result.failure(Exception("API error: ${response.status}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set profile temperature: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Set power level (register 1144)
     */
    suspend fun setSelectedPower(watts: Int): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val service = apiService ?: return@withContext Result.failure(Exception("Not connected"))
            val response = service.writeRegisters(mapOf("1144" to watts))
            if (response.status == "OK") {
                delay(WRITE_DELAY_MS)
                Result.success(Unit)
            } else {
                Result.failure(Exception("API error: ${response.status}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set power: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    // --- Energy Data ---
    
    suspend fun getEnergyTotals(): Result<EnergyTotals> = withContext(Dispatchers.IO) {
        requestMutex.withLock {
            try {
                val service = apiService ?: return@withContext Result.failure(Exception("Not connected"))
                val totalsResponse = service.getEnergyTotals()
                val historyResponse = service.getDailyEnergyHistory()
                
                if (totalsResponse.status == "OK" && historyResponse.status == "OK" 
                    && totalsResponse.registers != null && historyResponse.registers != null) {
                    val history = DailyEnergyHistory.fromRegisters(historyResponse.registers)
                    val totals = EnergyTotals.fromRegisters(totalsResponse.registers, history)
                    storeDailyEnergyHistory(history)
                    Result.success(totals)
                } else {
                    Result.failure(Exception("API error"))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to get energy totals: ${e.message}", e)
                Result.failure(e)
            }
        }
    }
    
    suspend fun getDailyEnergyHistory(): Result<DailyEnergyHistory> = withContext(Dispatchers.IO) {
        try {
            val service = apiService ?: return@withContext Result.failure(Exception("Not connected"))
            val response = service.getDailyEnergyHistory()
            if (response.status == "OK" && response.registers != null) {
                val history = DailyEnergyHistory.fromRegisters(response.registers)
                storeDailyEnergyHistory(history)
                Result.success(history)
            } else {
                Result.failure(Exception("API error"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get energy history: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    // --- Water Data ---
    
    suspend fun getWaterTotals(): Result<WaterTotals> = withContext(Dispatchers.IO) {
        requestMutex.withLock {
            try {
                val service = apiService ?: return@withContext Result.failure(Exception("Not connected"))
                val totalsResponse = service.getWaterTotals()
                val historyResponse = service.getDailyWaterHistory()
                
                if (totalsResponse.status == "OK" && historyResponse.status == "OK" 
                    && totalsResponse.registers != null && historyResponse.registers != null) {
                    val history = DailyWaterHistory.fromRegisters(historyResponse.registers)
                    val totals = WaterTotals.fromRegisters(totalsResponse.registers, history)
                    storeDailyWaterHistory(history)
                    Result.success(totals)
                } else {
                    Result.failure(Exception("API error"))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to get water totals: ${e.message}", e)
                Result.failure(e)
            }
        }
    }
    
    suspend fun getDailyWaterHistory(): Result<DailyWaterHistory> = withContext(Dispatchers.IO) {
        try {
            val service = apiService ?: return@withContext Result.failure(Exception("Not connected"))
            val response = service.getDailyWaterHistory()
            if (response.status == "OK" && response.registers != null) {
                val history = DailyWaterHistory.fromRegisters(response.registers)
                storeDailyWaterHistory(history)
                Result.success(history)
            } else {
                Result.failure(Exception("API error"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get water history: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    // --- Snapshot saving ---
    
    suspend fun saveConsumptionSnapshot(energy: EnergyTotals, water: WaterTotals) {
        try {
            consumptionDao.insertSnapshot(ConsumptionSnapshot(
                date = LocalDate.now().format(DATE_FORMAT),
                energyTodayKwh = energy.todayKwh,
                energyWeekKwh = energy.weekKwh,
                energyMonthKwh = energy.monthKwh,
                energyYearKwh = energy.yearKwh,
                waterTodayLiters = water.todayLiters,
                waterWeekLiters = water.weekLiters,
                waterMonthLiters = water.monthLiters,
                waterYearLiters = water.yearLiters
            ))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save snapshot: ${e.message}", e)
        }
    }
    
    // --- Local DB storage ---
    
    private suspend fun storeDailyEnergyHistory(history: DailyEnergyHistory) {
        try {
            val today = LocalDate.now()
            consumptionDao.insertDailyEnergies(history.dailyValues.map { daily ->
                DailyEnergyEntity(
                    date = today.minusDays(daily.daysAgo.toLong()).format(DATE_FORMAT),
                    energyKwh = daily.energyKwh
                )
            })
        } catch (e: Exception) {
            Log.e(TAG, "Failed to store energy history: ${e.message}", e)
        }
    }
    
    private suspend fun storeDailyWaterHistory(history: DailyWaterHistory) {
        try {
            val today = LocalDate.now()
            consumptionDao.insertDailyWaters(history.dailyValues.map { daily ->
                DailyWaterEntity(
                    date = today.minusDays(daily.daysAgo.toLong()).format(DATE_FORMAT),
                    waterLiters = daily.waterLiters
                )
            })
        } catch (e: Exception) {
            Log.e(TAG, "Failed to store water history: ${e.message}", e)
        }
    }
    
    suspend fun getStoredDailyEnergy(limit: Int = 90): List<DailyEnergyEntity> = consumptionDao.getRecentDailyEnergy(limit)
    suspend fun getStoredDailyWater(limit: Int = 90): List<DailyWaterEntity> = consumptionDao.getRecentDailyWater(limit)
}
