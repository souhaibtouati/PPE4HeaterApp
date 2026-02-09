package com.touati.ppe4heaterapp.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Generic API response wrapper for all Kospel PPE4.M API calls
 */
@JsonClass(generateAdapter = true)
data class ApiResponse(
    @Json(name = "ver") val version: String,
    @Json(name = "status") val status: String,
    @Json(name = "status_value") val statusValue: String,
    @Json(name = "res") val registers: Map<String, Int>? = null
)

/**
 * Write request for setting register values
 */
@JsonClass(generateAdapter = true)
data class WriteRequest(
    val registers: Map<String, Int>
)
