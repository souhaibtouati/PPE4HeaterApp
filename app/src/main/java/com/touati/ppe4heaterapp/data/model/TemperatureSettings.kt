package com.touati.ppe4heaterapp.data.model

/**
 * Temperature limits from registers 1014-1021
 * These define the allowed range for target and profile temperatures.
 * All 4 pairs are identical since the device enforces the same range globally.
 */
data class TemperatureLimits(
    val minTemp: Double,  // °C - Minimum allowed temperature
    val maxTemp: Double   // °C - Maximum allowed temperature (mirrors reg 1388)
) {
    companion object {
        const val DEFAULT_MIN = 30.0
        const val DEFAULT_MAX = 60.0
        
        /**
         * Parse temperature limits from registers 1014-1021
         */
        fun fromRegisters(registers: Map<String, Int>): TemperatureLimits {
            val minRaw = registers["1014"] ?: 300
            val maxRaw = registers["1015"] ?: 600
            
            return TemperatureLimits(
                minTemp = minRaw / 10.0,
                maxTemp = maxRaw / 10.0
            )
        }
    }
    
    fun isValidTemperature(celsius: Double): Boolean = celsius in minTemp..maxTemp
}

/**
 * Temperature settings from registers 1388-1395
 * Contains current temperature values and configuration.
 */
data class TemperatureSettings(
    val maxAllowedTemp: Double,      // °C - User-configurable max limit (LCD "Temp_Max")
    val modeFlag: Int,               // 0 = normal, 1 = demo mode
    val targetTemperature: Double,   // °C - Writable target temp
    val profile1Temp: Double,        // °C - Writable profile 1
    val profile2Temp: Double,        // °C - Writable profile 2
    val profile3Temp: Double,        // °C - Writable profile 3
    val hardwareMaxTemp: Double      // °C - Fixed safety limit (factory 70°C)
) {
    companion object {
        // Default fallback limits (should be overridden by TemperatureLimits from API)
        const val MIN_TEMP = 30.0
        const val MAX_TEMP = 60.0
        const val TEMP_STEP = 0.5
        
        /**
         * Parse temperature settings from API registers
         */
        fun fromRegisters(registers: Map<String, Int>): TemperatureSettings {
            return TemperatureSettings(
                maxAllowedTemp = (registers["1388"] ?: 600) / 10.0,
                modeFlag = registers["1390"] ?: 0,
                targetTemperature = (registers["1391"] ?: 450) / 10.0,
                profile1Temp = (registers["1392"] ?: 350) / 10.0,
                profile2Temp = (registers["1393"] ?: 450) / 10.0,
                profile3Temp = (registers["1394"] ?: 550) / 10.0,
                hardwareMaxTemp = (registers["1395"] ?: 700) / 10.0
            )
        }
        
        /**
         * Convert Celsius to register value (x10)
         */
        fun celsiusToRegisterValue(celsius: Double): Int {
            return (celsius * 10).toInt().coerceIn(300, 600)
        }
        
        /**
         * Validate temperature is within valid range
         */
        fun isValidTemperature(celsius: Double): Boolean {
            return celsius in MIN_TEMP..MAX_TEMP
        }
    }
    
    /**
     * Check if a target temperature matches one of the profiles
     */
    fun matchesProfile(target: Double): Int? {
        return when (target) {
            profile1Temp -> 1
            profile2Temp -> 2
            profile3Temp -> 3
            else -> null
        }
    }
    
    /**
     * Get temperature for a specific profile (1-3)
     */
    fun getProfileTemp(profile: Int): Double {
        return when (profile) {
            1 -> profile1Temp
            2 -> profile2Temp
            3 -> profile3Temp
            else -> targetTemperature
        }
    }
}

/**
 * Write request for temperature settings
 * The official app always writes all 5 registers together
 */
data class TemperatureWriteRequest(
    val modeFlag: Int = 0,
    val targetTemp: Double,
    val profile1Temp: Double,
    val profile2Temp: Double,
    val profile3Temp: Double
) {
    /**
     * Convert to register map for API write
     */
    fun toRegisterMap(): Map<String, Int> = mapOf(
        "1390" to modeFlag,
        "1391" to TemperatureSettings.celsiusToRegisterValue(targetTemp),
        "1392" to TemperatureSettings.celsiusToRegisterValue(profile1Temp),
        "1393" to TemperatureSettings.celsiusToRegisterValue(profile2Temp),
        "1394" to TemperatureSettings.celsiusToRegisterValue(profile3Temp)
    )
    
    companion object {
        /**
         * Create write request from current settings with updated target
         */
        fun fromSettingsWithNewTarget(settings: TemperatureSettings, newTarget: Double): TemperatureWriteRequest {
            return TemperatureWriteRequest(
                modeFlag = settings.modeFlag,
                targetTemp = newTarget,
                profile1Temp = settings.profile1Temp,
                profile2Temp = settings.profile2Temp,
                profile3Temp = settings.profile3Temp
            )
        }
        
        /**
         * Create write request from current settings with updated profile
         */
        fun fromSettingsWithNewProfile(
            settings: TemperatureSettings, 
            profileNumber: Int, 
            newTemp: Double
        ): TemperatureWriteRequest {
            return TemperatureWriteRequest(
                modeFlag = settings.modeFlag,
                targetTemp = settings.targetTemperature,
                profile1Temp = if (profileNumber == 1) newTemp else settings.profile1Temp,
                profile2Temp = if (profileNumber == 2) newTemp else settings.profile2Temp,
                profile3Temp = if (profileNumber == 3) newTemp else settings.profile3Temp
            )
        }
    }
}
