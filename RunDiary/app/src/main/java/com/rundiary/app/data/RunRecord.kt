package com.rundiary.app.data

/**
 * 一次跑步记录
 */
data class RunRecord(
    val id: Long = System.currentTimeMillis(),
    val dateTimeMillis: Long = System.currentTimeMillis(),
    val distanceKm: Double = 0.0,
    val temperatureC: Double? = null,
    val apparentTemperatureC: Double? = null,
    /** 风力等级 0–12（蒲福风级） */
    val windLevel: Int? = null,
    /** 相对湿度百分比 0–100 */
    val humidityPercent: Int? = null,
    val weatherText: String = "",
    val locationLabel: String = "",
    val outfit: String = "",
    val feelingScore: Int = 3,
    val feelingNote: String = "",
)
