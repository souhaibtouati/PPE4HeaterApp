package com.touati.ppe4heaterapp.data.model

/**
 * Daily water consumption history from registers 1576-1605
 * Contains 13 days of data (today + 12 previous days)
 */
data class DailyWaterHistory(
    val dailyValues: List<DailyWater>
) {
    companion object {
        private const val DAYS_COUNT = 13
        
        /**
         * Parse daily water from registers 1576-1605
         * Registers 1576-1577 are header/padding, actual data starts at 1578
         */
        fun fromRegisters(registers: Map<String, Int>): DailyWaterHistory {
            val dailyValues = (0 until DAYS_COUNT).map { dayOffset ->
                val lowReg = 1578 + (dayOffset * 2)
                val highReg = 1579 + (dayOffset * 2)
                
                val low = registers[lowReg.toString()] ?: 0
                val high = registers[highReg.toString()] ?: 0
                val deciLiters = (high.toLong() shl 16) or (low.toLong() and 0xFFFF)
                
                DailyWater(
                    daysAgo = dayOffset,
                    waterDl = deciLiters,
                    waterLiters = deciLiters / 10.0
                )
            }
            
            return DailyWaterHistory(dailyValues = dailyValues)
        }
    }
    
    val todayLiters: Double get() = dailyValues.firstOrNull()?.waterLiters ?: 0.0
    val weekLiters: Double get() = dailyValues.filter { it.daysAgo <= 6 }.sumOf { it.waterLiters }
}

data class DailyWater(
    val daysAgo: Int,
    val waterDl: Long,
    val waterLiters: Double
)

/**
 * Water period totals from registers 1628-1675
 * Contains year, month, week, and lifetime totals plus monthly history
 */
data class WaterTotals(
    val todayLiters: Double,
    val weekLiters: Double,
    val monthLiters: Double,
    val yearLiters: Double,
    val lifetimeLiters: Double,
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
         * Parse water totals from registers 1628-1675 and daily history
         */
        fun fromRegisters(
            totalsRegisters: Map<String, Int>, 
            dailyHistory: DailyWaterHistory? = null
        ): WaterTotals {
            // Lifetime total (registers 1640-1641)
            val lifetimeDl = readUint32(totalsRegisters, 1640)
            
            // Week total (registers 1646-1647) - or calculate from daily if unavailable
            val weekDl = readUint32(totalsRegisters, 1646).takeIf { it > 0 }
                ?: (dailyHistory?.weekLiters?.times(10)?.toLong() ?: 0L)
            
            // Year total (registers 1648-1649)
            val yearDl = readUint32(totalsRegisters, 1648)
            
            // Month total (registers 1650-1651)
            val monthDl = readUint32(totalsRegisters, 1650)
            
            // Monthly history (registers 1652-1675, 12 months)
            val monthlyHistory = (0 until 12).map { monthOffset ->
                val baseReg = 1652 + (monthOffset * 2)
                readUint32(totalsRegisters, baseReg) / 10.0
            }
            
            // Today from daily history
            val todayLiters = dailyHistory?.todayLiters ?: 0.0
            
            return WaterTotals(
                todayLiters = todayLiters,
                weekLiters = weekDl / 10.0,
                monthLiters = monthDl / 10.0,
                yearLiters = yearDl / 10.0,
                lifetimeLiters = lifetimeDl / 10.0,
                monthlyHistory = monthlyHistory
            )
        }
    }
    
    // Convenience conversions to cubic meters
    val todayCubicMeters: Double get() = todayLiters / 1000.0
    val weekCubicMeters: Double get() = weekLiters / 1000.0
    val monthCubicMeters: Double get() = monthLiters / 1000.0
    val yearCubicMeters: Double get() = yearLiters / 1000.0
    val lifetimeCubicMeters: Double get() = lifetimeLiters / 1000.0
}
