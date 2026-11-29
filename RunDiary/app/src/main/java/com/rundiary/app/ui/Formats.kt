package com.rundiary.app.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formats {
    private val dateFmt = SimpleDateFormat("yyyy年M月d日", Locale.CHINA)
    private val dateShortFmt = SimpleDateFormat("M月d日", Locale.CHINA)
    private val timeFmt = SimpleDateFormat("HH:mm", Locale.CHINA)
    private val weekdayFmt = SimpleDateFormat("EEE", Locale.CHINA)

    fun date(millis: Long): String = dateFmt.format(Date(millis))
    fun dateShort(millis: Long): String = dateShortFmt.format(Date(millis))
    fun time(millis: Long): String = timeFmt.format(Date(millis))
    fun weekday(millis: Long): String = weekdayFmt.format(Date(millis))

    fun distance(km: Double): String {
        val num = "%.2f".format(km).trimEnd('0').trimEnd('.')
        return if (num.isEmpty()) "0 km" else "$num km"
    }

    fun temp(v: Double?): String = v?.let { "%.1f°C".format(it) } ?: "—"

    /** 风力等级显示，如 "3级" */
    fun wind(level: Int?): String = level?.let { "$it 级" } ?: "—"

    /** 湿度显示，如 "62%" */
    fun humidity(percent: Int?): String = percent?.let { "$it%" } ?: "—"
}
