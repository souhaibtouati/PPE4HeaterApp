package com.touati.ppe4heaterapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Stores periodic snapshots of energy and water consumption from the device.
 * Each snapshot records the device-reported totals for today/week/month/year.
 */
@Entity(tableName = "consumption_snapshots")
data class ConsumptionSnapshot(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val date: String,  // "yyyy-MM-dd" format for grouping
    
    // Energy totals from device (kWh)
    val energyTodayKwh: Double,
    val energyWeekKwh: Double,
    val energyMonthKwh: Double,
    val energyYearKwh: Double,
    
    // Water totals from device (Liters)
    val waterTodayLiters: Double,
    val waterWeekLiters: Double,
    val waterMonthLiters: Double,
    val waterYearLiters: Double
)
