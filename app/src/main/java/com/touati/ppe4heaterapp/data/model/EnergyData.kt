package com.touati.ppe4heaterapp.data.model

/**
 * Daily energy consumption history from registers 1448-1477
 * Contains 13 days of data (today + 12 previous days)
 */
data class DailyEnergyHistory(
    val dailyValues: List<DailyEnergy>
) {
    companion object {
        private const val DAYS_COUNT = 13
        
        /**
         * Parse daily energy from registers 1448-1477
         * Registers 1448-1449 are header/padding, actual data starts at 1450
         */
        fun fromRegisters(registers: Map<String, Int>): DailyEnergyHistory {
            val dailyValues = (0 until DAYS_COUNT).map { dayOffset ->
                val lowReg = 1450 + (dayOffset * 2)
                val highReg = 1451 + (dayOffset * 2)
                
                val low = registers[lowReg.toString()] ?: 0
                val high = registers[highReg.toString()] ?: 0
                val wattHours = (high.toLong() shl 16) or (low.toLong() and 0xFFFF)
                
                DailyEnergy(
                    daysAgo = dayOffset,
                    energyWh = wattHours,
                    energyKwh = wattHours / 1000.0
                )
            }
            
            return DailyEnergyHistory(dailyValues = dailyValues)
        }
    }
    
    val todayKwh: Double get() = dailyValues.firstOrNull()?.energyKwh ?: 0.0
    val weekKwh: Double get() = dailyValues.filter { it.daysAgo <= 6 }.sumOf { it.energyKwh }
}

data class DailyEnergy(
    val daysAgo: Int,
    val energyWh: Long,
    val energyKwh: Double
)

/**
 * Energy period totals from registers 1500-1547
 * Contains year, month, week, and lifetime totals plus monthly history
 */
data class EnergyTotals(
    val todayKwh: Double,
    val weekKwh: Double,
    val monthKwh: Double,
    val yearKwh: Double,
    val lifetimeKwh: Double,
    val monthlyHistory: List<Double>  // Last 12 months, index 0 = last month
) {
    companion object {
        /**
         * Helper to read 32-bit value from register pair
         */
        private fun readUint32(registers: Map<String, Int>, lowReg: Int): Long {
            val low = registers[lowReg.toString()] ?: 0
            val high = registers[(lowReg + 1).toString()] ?: 0
            return (high.toLong() shl 16) or (low.toLong() and 0xFFFF)
        }
        
        /**
         * Parse energy totals from registers 1500-1547 and daily history
         */
        fun fromRegisters(
            totalsRegisters: Map<String, Int>, 
            dailyHistory: DailyEnergyHistory? = null
        ): EnergyTotals {
            // Week total (registers 1512-1513) — confirmed against LCD
            val weekWh = readUint32(totalsRegisters, 1512).takeIf { it > 0 }
                ?: (dailyHistory?.weekKwh?.times(1000)?.toLong() ?: 0L)
            
            // Month total (registers 1514-1515) — confirmed against LCD
            val monthWh = readUint32(totalsRegisters, 1514)
            
            // Year total (registers 1518-1519) — confirmed against LCD
            val yearWh = readUint32(totalsRegisters, 1518)
            
            // Lifetime total (registers 1522-1523)
            val lifetimeWh = readUint32(totalsRegisters, 1522)
            
            // Monthly history (registers 1524-1547, 12 months)
            val monthlyHistory = (0 until 12).map { monthOffset ->
                val baseReg = 1524 + (monthOffset * 2)
                readUint32(totalsRegisters, baseReg) / 1000.0
            }
            
            // Today from daily history
            val todayKwh = dailyHistory?.todayKwh ?: 0.0
            
            return EnergyTotals(
                todayKwh = todayKwh,
                weekKwh = weekWh / 1000.0,
                monthKwh = monthWh / 1000.0,
                yearKwh = yearWh / 1000.0,
                lifetimeKwh = lifetimeWh / 1000.0,
                monthlyHistory = monthlyHistory
            )
        }
    }
}
