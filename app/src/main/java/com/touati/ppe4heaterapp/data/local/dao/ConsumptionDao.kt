package com.touati.ppe4heaterapp.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.touati.ppe4heaterapp.data.local.entity.ConsumptionSnapshot
import com.touati.ppe4heaterapp.data.local.entity.DailyEnergyEntity
import com.touati.ppe4heaterapp.data.local.entity.DailyWaterEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ConsumptionDao {
    
    // --- Snapshots ---
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: ConsumptionSnapshot)
    
    @Query("SELECT * FROM consumption_snapshots ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestSnapshot(): ConsumptionSnapshot?
    
    @Query("SELECT * FROM consumption_snapshots WHERE date = :date ORDER BY timestamp DESC LIMIT 1")
    suspend fun getSnapshotForDate(date: String): ConsumptionSnapshot?
    
    // --- Daily Energy ---
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyEnergy(entry: DailyEnergyEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyEnergies(entries: List<DailyEnergyEntity>)
    
    @Query("SELECT * FROM daily_energy ORDER BY date DESC LIMIT :limit")
    suspend fun getRecentDailyEnergy(limit: Int = 90): List<DailyEnergyEntity>
    
    @Query("SELECT * FROM daily_energy ORDER BY date DESC LIMIT :limit")
    fun observeRecentDailyEnergy(limit: Int = 90): Flow<List<DailyEnergyEntity>>
    
    @Query("SELECT * FROM daily_energy WHERE date >= :startDate ORDER BY date ASC")
    suspend fun getDailyEnergySince(startDate: String): List<DailyEnergyEntity>
    
    @Query("SELECT SUM(energyKwh) FROM daily_energy WHERE date >= :startDate AND date <= :endDate")
    suspend fun getEnergySum(startDate: String, endDate: String): Double?
    
    // --- Daily Water ---
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyWater(entry: DailyWaterEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyWaters(entries: List<DailyWaterEntity>)
    
    @Query("SELECT * FROM daily_water ORDER BY date DESC LIMIT :limit")
    suspend fun getRecentDailyWater(limit: Int = 90): List<DailyWaterEntity>
    
    @Query("SELECT * FROM daily_water ORDER BY date DESC LIMIT :limit")
    fun observeRecentDailyWater(limit: Int = 90): Flow<List<DailyWaterEntity>>
    
    @Query("SELECT * FROM daily_water WHERE date >= :startDate ORDER BY date ASC")
    suspend fun getDailyWaterSince(startDate: String): List<DailyWaterEntity>
    
    @Query("SELECT SUM(waterLiters) FROM daily_water WHERE date >= :startDate AND date <= :endDate")
    suspend fun getWaterSum(startDate: String, endDate: String): Double?
    
    // --- Cleanup ---
    
    @Query("DELETE FROM consumption_snapshots WHERE timestamp < :beforeTimestamp")
    suspend fun deleteOldSnapshots(beforeTimestamp: Long)
    
    @Query("DELETE FROM daily_energy WHERE date < :beforeDate")
    suspend fun deleteOldDailyEnergy(beforeDate: String)
    
    @Query("DELETE FROM daily_water WHERE date < :beforeDate")
    suspend fun deleteOldDailyWater(beforeDate: String)
}
