package com.rundiary.app.weather

import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class GeoResult(
    val latitude: Double,
    val longitude: Double,
    val label: String,
)

data class WeatherSnapshot(
    val temperatureC: Double,
    val apparentTemperatureC: Double,
    /** 蒲福风级 0–12 */
    val windLevel: Int,
    val weatherCode: Int,
    /** 相对湿度 0–100，接口没返回时为 null */
    val humidityPercent: Int? = null,
) {
    val weatherText: String get() = weatherCodeText(weatherCode)
}

/** 蒲福风级：km/h → 0–12 */
fun beaufortFromKmh(kmh: Double): Int = when {
    kmh < 1.0 -> 0
    kmh <= 5.0 -> 1
    kmh <= 11.0 -> 2
    kmh <= 19.0 -> 3
    kmh <= 28.0 -> 4
    kmh <= 38.0 -> 5
    kmh <= 49.0 -> 6
    kmh <= 61.0 -> 7
    kmh <= 74.0 -> 8
    kmh <= 88.0 -> 9
    kmh <= 102.0 -> 10
    kmh <= 117.0 -> 11
    else -> 12
}

/** 风级 → 中文名 */
fun beaufortName(level: Int): String = when (level) {
    0 -> "无风"
    1 -> "软风"
    2 -> "轻风"
    3 -> "微风"
    4 -> "和风"
    5 -> "清劲风"
    6 -> "强风"
    7 -> "疾风"
    8 -> "大风"
    9 -> "烈风"
    10 -> "狂风"
    11 -> "暴风"
    else -> "飓风"
}

/**
 * Open-Meteo 天气接口（免费、无需 API key）。
 * 所有网络调用都是阻塞式的，必须放在 IO 协程里调用。
 */
object WeatherService {

    private const val CONNECT_TIMEOUT = 10_000
    private const val READ_TIMEOUT = 10_000

    /** 按经纬度 + 时间取当时天气 */
    fun fetchWeather(latitude: Double, longitude: Double, timeMillis: Long): WeatherSnapshot? {
        val date = format("yyyy-MM-dd", timeMillis)
        val hour = format("HH", timeMillis)
        val tz = TimeZone.getDefault().id

        val url =
            "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$latitude&longitude=$longitude" +
                "&hourly=temperature_2m,apparent_temperature,weather_code,wind_speed_10m,relative_humidity_2m" +
                "&start_date=$date&end_date=$date" +
                "&wind_speed_unit=kmh" +
                "&timezone=" + URLEncoder.encode(tz, "UTF-8")

        val body = httpGet(url) ?: return null
        return try {
            val root = JSONObject(body)
            val hourly = root.getJSONObject("hourly")
            val times = hourly.getJSONArray("time")
            var index = -1
            for (i in 0 until times.length()) {
                if (times.getString(i).startsWith("${date}T$hour")) {
                    index = i
                    break
                }
            }
            if (index < 0) return null

            val temp = hourly.optJSONArray("temperature_2m")?.optDouble(index, Double.NaN)
            val feels = hourly.optJSONArray("apparent_temperature")?.optDouble(index, Double.NaN)
            val wind = hourly.optJSONArray("wind_speed_10m")?.optDouble(index, Double.NaN)
            val code = hourly.optJSONArray("weather_code")?.optInt(index, -1)
            val humidity = hourly.optJSONArray("relative_humidity_2m")
                ?.optDouble(index, Double.NaN)
                ?.takeIf { !it.isNaN() }
                ?.let { Math.round(it).toInt().coerceIn(0, 100) }

            if (temp == null || temp.isNaN() || code == null || code < 0) return null
            WeatherSnapshot(
                temperatureC = round1(temp),
                apparentTemperatureC = feels?.takeIf { !it.isNaN() }?.let { round1(it) } ?: round1(temp),
                windLevel = beaufortFromKmh(wind?.takeIf { !it.isNaN() } ?: 0.0),
                weatherCode = code,
                humidityPercent = humidity,
            )
        } catch (e: Exception) {
            null
        }
    }

    /** 城市名 → 坐标（定位失败时的兜底） */
    fun geocode(cityName: String): GeoResult? {
        val name = cityName.trim()
        if (name.isEmpty()) return null
        val url =
            "https://geocoding-api.open-meteo.com/v1/search" +
                "?name=" + URLEncoder.encode(name, "UTF-8") +
                "&count=1&language=zh&format=json"
        val body = httpGet(url) ?: return null
        return try {
            val results = JSONObject(body).optJSONArray("results") ?: return null
            if (results.length() == 0) return null
            val first = results.getJSONObject(0)
            val label = buildString {
                append(first.optString("name", name))
                val admin = first.optString("admin1", "")
                if (admin.isNotEmpty() && admin != first.optString("name", "")) {
                    append("·").append(admin)
                }
            }
            GeoResult(
                latitude = first.getDouble("latitude"),
                longitude = first.getDouble("longitude"),
                label = label,
            )
        } catch (e: Exception) {
            null
        }
    }

    /** 坐标 → 城市/区名（自动填位置用，BigDataCloud 免费接口，中文） */
    fun reverseGeocode(latitude: Double, longitude: Double): String? {
        val url =
            "https://api-bdc.io/data/reverse-geocode-client" +
                "?latitude=$latitude&longitude=$longitude&localityLanguage=zh"
        val body = httpGet(url) ?: return null
        return try {
            val obj = JSONObject(body)
            val city = obj.optString("city", "").ifBlank { obj.optString("principalSubdivision", "") }
            val locality = obj.optString("locality", "")
            val sub = obj.optString("principalSubdivision", "")
            buildString {
                val head = city.ifBlank { sub }
                append(head)
                if (locality.isNotBlank() && locality != head) {
                    if (head.isNotBlank()) append("·")
                    append(locality)
                }
            }.ifBlank { null }
        } catch (e: Exception) {
            null
        }
    }

    private fun httpGet(urlString: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            val conn0 = URL(urlString).openConnection() as HttpURLConnection
            conn = conn0
            conn0.connectTimeout = CONNECT_TIMEOUT
            conn0.readTimeout = READ_TIMEOUT
            conn0.requestMethod = "GET"
            conn0.instanceFollowRedirects = true
            if (conn0.responseCode != 200) return null
            BufferedReader(InputStreamReader(conn0.inputStream, Charsets.UTF_8)).use { it.readText() }
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun format(pattern: String, millis: Long): String =
        SimpleDateFormat(pattern, Locale.US).apply { timeZone = TimeZone.getDefault() }.format(Date(millis))

    private fun round1(v: Double): Double = Math.round(v * 10.0) / 10.0
}

/** WMO 天气代码 → 中文 */
fun weatherCodeText(code: Int): String = when (code) {
    0 -> "晴"
    1 -> "大部晴朗"
    2 -> "局部多云"
    3 -> "阴"
    45 -> "雾"
    48 -> "雾凇"
    51 -> "小毛毛雨"
    53 -> "毛毛雨"
    55 -> "大毛毛雨"
    56 -> "冻毛毛雨"
    57 -> "强冻毛毛雨"
    61 -> "小雨"
    63 -> "中雨"
    65 -> "大雨"
    66 -> "冻雨"
    67 -> "强冻雨"
    71 -> "小雪"
    73 -> "中雪"
    75 -> "大雪"
    77 -> "米雪"
    80 -> "小阵雨"
    81 -> "阵雨"
    82 -> "强阵雨"
    85 -> "小阵雪"
    86 -> "大阵雪"
    95 -> "雷暴"
    96 -> "雷暴伴冰雹"
    99 -> "强雷暴伴冰雹"
    else -> ""
}
