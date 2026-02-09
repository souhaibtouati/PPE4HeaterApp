package com.touati.ppe4heaterapp.data.model

/**
 * Device error codes from registers 1130-1133
 * 
 * Error Word 1 (1130-1131): Critical errors that LOCK OUT heat output (E01-E11)
 * Error Word 2 (1132-1133): Warnings that affect operating comfort (W01-W17)
 * 
 * Mappings from official PPE4.M manual and firmware IDS keys.
 */
object ErrorCodes {
    
    /**
     * Error Word 1 flags (registers 1130-1131)
     * CRITICAL ERRORS - These lock out the heating output
     */
    enum class ErrorWord1(
        val bit: Int, 
        val errorCode: String, 
        val lcdText: String, 
        val messageKey: String, 
        val description: String,
        val isCritical: Boolean = false
    ) {
        E02_INLET_SENSOR(0, "E02", "TIN", "IDS_62", 
            "Inlet temperature sensor failure / missing / short to ground"),
        E03_OUTLET_SENSOR(1, "E03", "TOUT", "IDS_63", 
            "Outlet temperature sensor failure / missing / short to ground"),
        E04_SENSORS_REVERSED(2, "E04", "OUT/IN", "IDS_64", 
            "Temperature sensor connections reversed / altered response"),
        E05_AIR2(3, "E05", "AIR2", "IDS_65", 
            "Air clog in water circuit / vane flow meter dirty or failed"),
        E06_AIR(4, "E06", "AIR", "IDS_66", 
            "Air clog / pressure switch triggered / supply phase voltage lost"),
        E07_OVERTEMP(5, "E07", "T MAX", "IDS_67", 
            "Outlet water overtemperature / flow rate fluctuations"),
        E08_FLOW(6, "E08", "FLOW", "IDS_68", 
            "Air clog in water circuit / water supply pressure too high"),
        E09_NO_SYNC(7, "E09", "3F", "IDS_69", 
            "No mains grid sync signal / supply phase voltage lost"),
        E10_CONFIG(8, "E10", "CONFIG", "IDS_70", 
            "Illegal hardware configuration (DIP switches)"),
        E01_TRIAC_FAILURE(9, "E01", "Power Off", "IDS_71", 
            "⚠️ Triac failure — ISOLATE POWER IMMEDIATELY", isCritical = true),
        E11_CONTROL_FAILURE(10, "E11", "Power Off", "IDS_72", 
            "⚠️ Control system failure — ISOLATE POWER IMMEDIATELY", isCritical = true);
        
        companion object {
            fun fromBitfield(value: Long): List<ErrorWord1> {
                return entries.filter { (value and (1L shl it.bit)) != 0L }
            }
        }
    }
    
    /**
     * Error Word 2 flags (registers 1132-1133)
     * WARNINGS - Affect operating comfort but may not lock out heat output
     */
    enum class ErrorWord2(
        val bit: Int, 
        val warningCode: String, 
        val messageKey: String, 
        val description: String
    ) {
        W01_AIR_WHILE_HEATING(0, "W01", "IDS_73", 
            "E06 AIR error occurred while heating"),
        W02_AIR2_WHILE_HEATING(1, "W02", "IDS_74", 
            "E05 AIR2 error occurred while heating"),
        W03_FLOW_WHILE_HEATING(2, "W03", "IDS_75", 
            "E08 FLOW error occurred while heating"),
        W04_TMAX_WHILE_HEATING(3, "W04", "IDS_76", 
            "E07 T MAX error occurred while heating"),
        W05_PRESSURE_SWITCH(4, "W05", "IDS_77", 
            "Pressure switch tripped / incorrect DIP switches / heater or triac failure / phase lost"),
        W06_LOW_BATTERY(5, "W06", "IDS_78", 
            "Low battery"),
        W07_BATTERY_DRAINED(6, "W07", "IDS_79", 
            "Battery drained"),
        W08_SENSOR_ALTERED(7, "W08", "IDS_80", 
            "Altered response of one or both temperature sensors"),
        W09_CONTROL_PCB_1(8, "W09", "IDS_81", 
            "Control PCB failure"),
        W10_CONTROL_PCB_2(9, "W10", "IDS_82", 
            "Control PCB failure"),
        W11_WIFI_MODULE(10, "W11", "IDS_83", 
            "WiFi module failure"),
        W12_CONTROL_PCB_3(11, "W12", "IDS_84", 
            "Control PCB failure"),
        W13_ENVIRONMENT_INLET(12, "W13", "IDS_85", 
            "Environment conditions out of limits / inlet temperature sensor failure"),
        W14_OUTLET_SENSOR(13, "W14", "IDS_86", 
            "Outlet temperature sensor failed"),
        W15_ENVIRONMENT_PCB(14, "W15", "IDS_87", 
            "Environment conditions out of limits / control PCB failure"),
        W16_ENVIRONMENT_INLET_2(15, "W16", "IDS_88", 
            "Environment conditions out of limits / inlet temperature sensor failure"),
        W17_ENVIRONMENT_PCB_2(16, "W17", "IDS_89", 
            "Environment conditions out of limits / control PCB failure");
        
        companion object {
            fun fromBitfield(value: Long): List<ErrorWord2> {
                return entries.filter { (value and (1L shl it.bit)) != 0L }
            }
        }
    }
    
    /**
     * Status flags from registers 1128-1129
     */
    object StatusFlags {
        const val BIT_DEVICE_POWERED = 0
        const val BIT_POWER_LIMIT_ACTIVE = 5
        const val BIT_STANDBY_READY = 9
        const val BIT_TEMP_REGULATION_AVAILABLE = 10
        const val BIT_TEMPERATURE_LOCKED = 11
        const val BIT_COMMUNICATION_OK = 16
        
        fun isPowerLimited(statusWord: Long): Boolean = (statusWord and (1L shl BIT_POWER_LIMIT_ACTIVE)) != 0L
        fun isTemperatureLocked(statusWord: Long): Boolean = (statusWord and (1L shl BIT_TEMPERATURE_LOCKED)) != 0L
        fun isStandbyReady(statusWord: Long): Boolean = (statusWord and (1L shl BIT_STANDBY_READY)) != 0L
        fun isCommunicationOk(statusWord: Long): Boolean = (statusWord and (1L shl BIT_COMMUNICATION_OK)) != 0L
    }
}

/**
 * Parsed device errors and warnings
 * 
 * - errors1: Critical errors (E01-E11) that lock out heat output
 * - errors2: Warnings (W01-W17) that affect operating comfort
 */
data class DeviceErrors(
    val errorWord1: Long,
    val errorWord2: Long,
    val errors1: List<ErrorCodes.ErrorWord1>,
    val errors2: List<ErrorCodes.ErrorWord2>
) {
    /** True if any critical error is present (heat output locked) */
    val hasCriticalErrors: Boolean = errorWord1 != 0L
    
    /** True if any warning is present */
    val hasWarnings: Boolean = errorWord2 != 0L
    
    /** True if any error or warning is present */
    val hasErrors: Boolean = hasCriticalErrors || hasWarnings
    
    /** Critical errors that require immediate power isolation */
    val immediateActionRequired: List<ErrorCodes.ErrorWord1> = 
        errors1.filter { it.isCritical }
    
    /** All error descriptions (critical errors first, then warnings) */
    val allErrors: List<String> = errors1.map { "${it.errorCode}: ${it.description}" } + 
                                   errors2.map { "${it.warningCode}: ${it.description}" }
    
    /** Error codes for display (e.g., "E02", "W05") */
    val errorCodes: List<String> = errors1.map { it.errorCode } + errors2.map { it.warningCode }
    
    /** LCD text for errors (e.g., "TIN", "AIR") */
    val lcdTexts: List<String> = errors1.map { it.lcdText }
    
    val errorCount: Int = errors1.size + errors2.size
    
    companion object {
        fun fromRegisters(registers: Map<String, Int>): DeviceErrors {
            val low1 = registers["1130"] ?: 0
            val high1 = registers["1131"] ?: 0
            val errorWord1 = (high1.toLong() shl 16) or (low1.toLong() and 0xFFFF)
            
            val low2 = registers["1132"] ?: 0
            val high2 = registers["1133"] ?: 0
            val errorWord2 = (high2.toLong() shl 16) or (low2.toLong() and 0xFFFF)
            
            return DeviceErrors(
                errorWord1 = errorWord1,
                errorWord2 = errorWord2,
                errors1 = ErrorCodes.ErrorWord1.fromBitfield(errorWord1),
                errors2 = ErrorCodes.ErrorWord2.fromBitfield(errorWord2)
            )
        }
        
        val NONE = DeviceErrors(0L, 0L, emptyList(), emptyList())
    }
}
