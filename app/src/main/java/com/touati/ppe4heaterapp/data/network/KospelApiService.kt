package com.touati.ppe4heaterapp.data.network

import com.touati.ppe4heaterapp.data.model.ApiResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Retrofit service for Kospel PPE4.M HTTP API
 * Based on reverse-engineered firmware documentation v2.0
 */
interface KospelApiService {
    
    /**
     * Get temperature limits (allowed range for target and profiles)
     * Registers 1014-1021 — 4 identical min/max pairs
     */
    @GET("api/1014/8")
    suspend fun getTemperatureLimits(): ApiResponse
    
    /**
     * Get live operational data
     * Registers 1128-1152 — status, errors, temps, flow, power, clock
     */
    @GET("api/1128/25")
    suspend fun getLiveData(): ApiResponse
    
    /**
     * Get temperature settings
     * Registers 1388-1395 — max allowed, mode flag, target, profiles, hw max
     */
    @GET("api/1388/8")
    suspend fun getTemperatureSettings(): ApiResponse
    
    /**
     * Get daily energy history (13 days)
     * Registers 1448-1477
     */
    @GET("api/1448/30")
    suspend fun getDailyEnergyHistory(): ApiResponse
    
    /**
     * Get energy period totals (year, month, week, lifetime, monthly history)
     * Registers 1500-1547
     */
    @GET("api/1500/48")
    suspend fun getEnergyTotals(): ApiResponse
    
    /**
     * Get daily water history (13 days)
     * Registers 1576-1605
     */
    @GET("api/1576/30")
    suspend fun getDailyWaterHistory(): ApiResponse
    
    /**
     * Get water period totals (year, month, week, lifetime, monthly history)
     * Registers 1628-1675
     */
    @GET("api/1628/48")
    suspend fun getWaterTotals(): ApiResponse
    
    /**
     * Write register values (temperature settings, power level)
     * Content-Type: application/json
     * Body: {"1390": mode, "1391": target, "1392": p1, "1393": p2, "1394": p3}
     */
    @POST("api/write")
    suspend fun writeRegisters(@Body registers: Map<String, Int>): ApiResponse
    
    /**
     * Generic read operation for custom register ranges
     */
    @GET("api/{start}/{count}")
    suspend fun readRegisters(
        @Path("start") startRegister: Int,
        @Path("count") count: Int
    ): ApiResponse
}
