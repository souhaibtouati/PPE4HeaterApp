package com.touati.ppe4heaterapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Stores daily energy consumption values.
 * One row per day - updated with latest device reading.
 */
@Entity(tableName = "daily_energy")
data class DailyEnergyEntity(
    @PrimaryKey val date: String,  // "yyyy-MM-dd"
    val energyKwh: Double,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Stores daily water consumption values.
 * One row per day - updated with latest device reading.
 */
@Entity(tableName = "daily_water")
data class DailyWaterEntity(
    @PrimaryKey val date: String,  // "yyyy-MM-dd"
    val waterLiters: Double,
    val timestamp: Long = System.currentTimeMillis()
)
