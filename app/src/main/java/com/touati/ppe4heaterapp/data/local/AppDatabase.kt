package com.touati.ppe4heaterapp.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.touati.ppe4heaterapp.data.local.dao.ConsumptionDao
import com.touati.ppe4heaterapp.data.local.entity.ConsumptionSnapshot
import com.touati.ppe4heaterapp.data.local.entity.DailyEnergyEntity
import com.touati.ppe4heaterapp.data.local.entity.DailyWaterEntity

@Database(
    entities = [
        ConsumptionSnapshot::class,
        DailyEnergyEntity::class,
        DailyWaterEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun consumptionDao(): ConsumptionDao
}
