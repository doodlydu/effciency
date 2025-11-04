package com.example.efficiency_tracker.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

// 🧮 Data class representing one task entry
data class TaskData(
    val importance: Double,
    val quality: Double,
    val plannedHours: Double,
    val achievedHours: Double
)

// 🧠 Data class representing a full day’s efficiency summary
data class EfficiencyData(
    val dayType: String,
    val efficiency: Double,
    val tasks: List<TaskData>
)

// 🌐 Retrofit interface for backend API calls
interface EfficiencyApi {
    @POST("api/store_efficiency")
    suspend fun storeEfficiency(
        @Body data: EfficiencyData
    ): Response<Map<String, Any>>
}
