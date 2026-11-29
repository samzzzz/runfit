package com.rundiary.app.data

import android.content.Context
import com.rundiary.app.weather.beaufortFromKmh
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 轻量本地存储：把记录序列化成 JSON 文件，数据量小（个人跑步日志），无需引入数据库。
 */
class RecordRepository(context: Context) {

    private val file = File(context.filesDir, "runs.json")
    private val _records = MutableStateFlow<List<RunRecord>>(emptyList())
    val records: StateFlow<List<RunRecord>> = _records

    init {
        load()
    }

    @Synchronized
    private fun load() {
        if (!file.exists()) {
            _records.value = emptyList()
            return
        }
        val text = try {
            file.readText()
        } catch (e: Exception) {
            ""
        }
        _records.value = try {
            val arr = JSONArray(text)
            buildList {
                for (i in 0 until arr.length()) {
                    add(arr.getJSONObject(i).toRecord())
                }
            }.sortedByDescending { it.dateTimeMillis }
        } catch (e: Exception) {
            // 文件损坏时备份一份，避免数据彻底丢失
            try {
                file.renameTo(File(contextFilesDirBackupName()))
            } catch (_: Exception) {
            }
            emptyList()
        }
    }

    private fun contextFilesDirBackupName() = file.absolutePath + ".broken"

    @Synchronized
    fun upsert(record: RunRecord) {
        val current = _records.value.toMutableList()
        val idx = current.indexOfFirst { it.id == record.id }
        if (idx >= 0) current[idx] = record else current.add(record)
        _records.value = current.sortedByDescending { it.dateTimeMillis }
        save()
    }

    @Synchronized
    fun delete(id: Long) {
        _records.value = _records.value.filterNot { it.id == id }
        save()
    }

    @Synchronized
    private fun save() {
        val arr = JSONArray()
        _records.value.forEach { arr.put(it.toJson()) }
        val tmp = File(file.parentFile, "runs.json.tmp")
        tmp.writeText(arr.toString())
        if (!tmp.renameTo(file)) {
            file.writeText(arr.toString())
            tmp.delete()
        }
    }

    /** 最近一次记录的穿搭，用于"填入上次穿搭" */
    fun lastOutfit(): String? = _records.value
        .sortedByDescending { it.dateTimeMillis }
        .firstOrNull { it.outfit.isNotBlank() }
        ?.outfit
}

private fun RunRecord.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("dateTimeMillis", dateTimeMillis)
    put("distanceKm", distanceKm)
    if (temperatureC != null) put("temperatureC", temperatureC) else put("temperatureC", JSONObject.NULL)
    if (apparentTemperatureC != null) put("apparentTemperatureC", apparentTemperatureC)
    else put("apparentTemperatureC", JSONObject.NULL)
    if (windLevel != null) put("windLevel", windLevel) else put("windLevel", JSONObject.NULL)
    if (humidityPercent != null) put("humidityPercent", humidityPercent) else put("humidityPercent", JSONObject.NULL)
    put("weatherText", weatherText)
    put("locationLabel", locationLabel)
    put("outfit", outfit)
    put("feelingScore", feelingScore)
    put("feelingNote", feelingNote)
}

private fun JSONObject.toRecord(): RunRecord = RunRecord(
    id = getLong("id"),
    dateTimeMillis = getLong("dateTimeMillis"),
    distanceKm = optDouble("distanceKm", 0.0),
    temperatureC = if (isNull("temperatureC")) null else optDouble("temperatureC").takeIf { !it.isNaN() },
    apparentTemperatureC = if (isNull("apparentTemperatureC")) null
    else optDouble("apparentTemperatureC").takeIf { !it.isNaN() },
    windLevel = when {
        !isNull("windLevel") && optInt("windLevel", -1) in 0..12 -> optInt("windLevel")
        // 兼容旧数据：曾经存过 km/h
        !isNull("windSpeedKmh") -> optDouble("windSpeedKmh").takeIf { !it.isNaN() }
            ?.let { beaufortFromKmh(it) }
        else -> null
    },
    humidityPercent = if (isNull("humidityPercent")) null
    else optInt("humidityPercent", -1).takeIf { it in 0..100 },
    weatherText = optString("weatherText", ""),
    locationLabel = optString("locationLabel", ""),
    outfit = optString("outfit", ""),
    feelingScore = optInt("feelingScore", 3).coerceIn(1, 5),
    feelingNote = optString("feelingNote", ""),
)
