package com.touati.ppe4heaterapp.data.model

import java.time.LocalDateTime

/**
 * Live operational data from registers 1128-1152
 * Contains temperatures, flow, power, status flags, error codes, and device clock.
 */
data class LiveData(
    // Status bitfield (32-bit from registers 1128-1129)
    val statusWord: Long,
    
    // Error bitfields (32-bit each from registers 1130-1133)
    val errors: DeviceErrors,
    
    // Temperatures (in Celsius)
    val inletTemperature: Double,
    val outletTemperature: Double,
    val auxiliaryTemperature: Double,  // Register 1136 (not used by official app)
    
    // Flow & Power
    val flowRate: Double,              // liters per minute
    val currentPowerWatts: Int,        // watts
    val currentPowerKw: Double,        // kW (derived)
    
    // Heating Control
    val activeSetpoint: Double,        // °C - Current target (read-only from 1140)
    val heatingStage: Int,             // 0 = off, >0 = number of active stages
    val minFlowThreshold: Int,         // Minimum flow setting
    val ratedPower: Int,               // Device rated power in watts
    val selectedPowerWatts: Int,       // Selected power level in watts
    val selectedPowerKw: Double,       // kW (derived)
    
    // Device Clock
    val deviceTime: LocalDateTime,
    
    // Derived status flags
    val isHeating: Boolean,
    val isPowerLimited: Boolean,
    val isTemperatureLocked: Boolean,
    val hasErrors: Boolean
) {
    companion object {
        /**
         * Parse live data from API registers
         */
        fun fromRegisters(registers: Map<String, Int>): LiveData {
            // Parse 32-bit status word
            val statusLow = registers["1128"] ?: 0
            val statusHigh = registers["1129"] ?: 0
            val statusWord = (statusHigh.toLong() shl 16) or (statusLow.toLong() and 0xFFFF)
            
            // Parse errors
            val errors = DeviceErrors.fromRegisters(registers)
            
            // Parse clock
            val year = 2000 + (registers["1146"] ?: 0)
            val month = (registers["1147"] ?: 1).coerceIn(1, 12)
            val day = (registers["1148"] ?: 1).coerceIn(1, 28)
            val hour = (registers["1150"] ?: 0).coerceIn(0, 23)
            val minute = (registers["1151"] ?: 0).coerceIn(0, 59)
            val second = (registers["1152"] ?: 0).coerceIn(0, 59)
            
            val currentPowerWatts = registers["1138"] ?: 0
            val selectedPowerWatts = registers["1144"] ?: 0
            val heatingStage = registers["1141"] ?: 0
            
            return LiveData(
                statusWord = statusWord,
                errors = errors,
                inletTemperature = (registers["1134"] ?: 0) / 10.0,
                outletTemperature = (registers["1135"] ?: 0) / 10.0,
                auxiliaryTemperature = (registers["1136"] ?: 0) / 10.0,
                flowRate = (registers["1137"] ?: 0) / 10.0,
                currentPowerWatts = currentPowerWatts,
                currentPowerKw = currentPowerWatts / 1000.0,
                activeSetpoint = (registers["1140"] ?: 0) / 10.0,
                heatingStage = heatingStage,
                minFlowThreshold = registers["1142"] ?: 0,
                ratedPower = registers["1143"] ?: 0,
                selectedPowerWatts = selectedPowerWatts,
                selectedPowerKw = selectedPowerWatts / 1000.0,
                deviceTime = try {
                    LocalDateTime.of(year, month, day, hour, minute, second)
                } catch (e: Exception) {
                    LocalDateTime.now()
                },
                isHeating = heatingStage != 0,
                isPowerLimited = ErrorCodes.StatusFlags.isPowerLimited(statusWord),
                isTemperatureLocked = ErrorCodes.StatusFlags.isTemperatureLocked(statusWord),
                hasErrors = errors.hasErrors
            )
        }
    }
}
