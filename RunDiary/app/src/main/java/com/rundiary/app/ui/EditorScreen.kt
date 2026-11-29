package com.rundiary.app.ui

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.rundiary.app.data.RunRecord
import com.rundiary.app.location.LocationProvider
import com.rundiary.app.weather.WeatherService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    record: RunRecord,
    isEdit: Boolean,
    viewModel: AppViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var dateTime by remember { mutableStateOf(record.dateTimeMillis) }
    var distance by remember { mutableStateOf(if (record.distanceKm > 0) trimNum(record.distanceKm) else "") }
    var temperature by remember { mutableStateOf(record.temperatureC?.let { trimNum(it) } ?: "") }
    var apparent by remember { mutableStateOf(record.apparentTemperatureC?.let { trimNum(it) } ?: "") }
    var windLevel by remember { mutableStateOf(record.windLevel?.toString() ?: "") }
    var humidity by remember { mutableStateOf(record.humidityPercent?.toString() ?: "") }
    var weatherText by remember { mutableStateOf(record.weatherText) }
    var locationLabel by remember { mutableStateOf(record.locationLabel) }
    var cityQuery by remember { mutableStateOf("") }
    var outfit by remember { mutableStateOf(record.outfit) }
    var score by remember { mutableStateOf(record.feelingScore) }
    var note by remember { mutableStateOf(record.feelingNote) }

    var fetching by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf(false) }

    fun toast(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    fun parseNum(s: String): Double? = s.trim().replace(",", ".").toDoubleOrNull()

    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            fetchWeather(
                scope = scope,
                cityQuery = cityQuery,
                useGps = true,
                timeMillis = dateTime,
                onFetching = { fetching = it },
                onResult = { label, snap ->
                    if (label.isNotBlank()) locationLabel = label
                    if (snap != null) {
                        temperature = trimNum(snap.temperatureC)
                        apparent = trimNum(snap.apparentTemperatureC)
                        windLevel = snap.windLevel.toString()
                        humidity = snap.humidityPercent?.toString() ?: ""
                        weatherText = snap.weatherText
                        toast("已填入天气、湿度和城市")
                    } else {
                        toast("天气获取失败，可手动填写")
                    }
                },
                context = context,
            )
        } else {
            toast("没有定位权限，可用城市名获取天气")
        }
    }

    fun startFetch() {
        if (fetching) return
        if (LocationProvider.hasPermission(context)) {
            fetchWeather(
                scope = scope,
                cityQuery = cityQuery,
                useGps = true,
                timeMillis = dateTime,
                onFetching = { fetching = it },
                onResult = { label, snap ->
                    if (label.isNotBlank()) locationLabel = label
                    if (snap != null) {
                        temperature = trimNum(snap.temperatureC)
                        apparent = trimNum(snap.apparentTemperatureC)
                        windLevel = snap.windLevel.toString()
                        humidity = snap.humidityPercent?.toString() ?: ""
                        weatherText = snap.weatherText
                        toast("已填入天气、湿度和城市")
                    } else {
                        toast("天气获取失败，可手动填写")
                    }
                },
                context = context,
            )
        } else {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "编辑记录" else "新增记录", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (isEdit) {
                        IconButton(onClick = { pendingDelete = true }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "删除")
                        }
                    }
                    IconButton(onClick = {
                        val dist = parseNum(distance) ?: 0.0
                        if (dist <= 0) {
                            toast("请填写跑步距离")
                            return@IconButton
                        }
                        viewModel.save(
                            RunRecord(
                                id = record.id,
                                dateTimeMillis = dateTime,
                                distanceKm = dist,
                                temperatureC = parseNum(temperature),
                                apparentTemperatureC = parseNum(apparent),
                                windLevel = windLevel.trim().toIntOrNull()?.coerceIn(0, 12),
                                humidityPercent = humidity.trim().toIntOrNull()?.coerceIn(0, 100),
                                weatherText = weatherText.trim(),
                                locationLabel = locationLabel.trim(),
                                outfit = outfit.trim(),
                                feelingScore = score,
                                feelingNote = note.trim(),
                            ),
                        )
                        toast("已保存")
                        onBack()
                    }) {
                        Icon(Icons.Outlined.Save, contentDescription = "保存")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.height(0.dp))

            // 时间
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = dateTime }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val c = Calendar.getInstance().apply { timeInMillis = dateTime }
                                c.set(y, m, d)
                                dateTime = c.timeInMillis
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH),
                        ).show()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(Formats.date(dateTime))
                }
                Spacer(Modifier.width(10.dp))
                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = dateTime }
                        TimePickerDialog(
                            context,
                            { _, h, mi ->
                                val c = Calendar.getInstance().apply { timeInMillis = dateTime }
                                c.set(Calendar.HOUR_OF_DAY, h)
                                c.set(Calendar.MINUTE, mi)
                                dateTime = c.timeInMillis
                            },
                            cal.get(Calendar.HOUR_OF_DAY),
                            cal.get(Calendar.MINUTE),
                            true,
                        ).show()
                    },
                ) {
                    Text(Formats.time(dateTime))
                }
            }

            // 距离
            OutlinedTextField(
                value = distance,
                onValueChange = { distance = it },
                label = { Text("跑步距离（公里）") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )

            // 天气
            SectionTitle(icon = { Icon(Icons.Outlined.WbSunny, null, modifier = Modifier.size(18.dp)) },
                text = "天气（可自动获取，也可手改）")

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = cityQuery,
                    onValueChange = { cityQuery = it },
                    label = { Text("城市名（没定位时用）") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { startFetch() },
                    enabled = !fetching,
                    modifier = Modifier.height(56.dp),
                ) {
                    if (fetching) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(Icons.Outlined.Cloud, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("获取")
                    }
                }
            }

            OutlinedTextField(
                value = locationLabel,
                onValueChange = { locationLabel = it },
                label = { Text("城市/位置（点「获取」自动填，可改）") },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        Icons.Outlined.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumField("温度 °C", temperature, { temperature = it }, Modifier.weight(1f))
                NumField("体感 °C", apparent, { apparent = it }, Modifier.weight(1f))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumField(
                    "湿度 %", humidity, { humidity = it }, Modifier.weight(1f),
                    keyboardType = KeyboardType.Number,
                )
                NumField("风力（0-12 级）", windLevel, { windLevel = it }, Modifier.weight(1f))
            }

            if (windLevel.trim().toIntOrNull() != null) {
                Text(
                    "${windLevel.trim().toIntOrNull()} 级 · " +
                        com.rundiary.app.weather.beaufortName(windLevel.trim().toIntOrNull()!!),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                )
            }

            OutlinedTextField(
                value = weatherText,
                onValueChange = { weatherText = it },
                label = { Text("天气状况，如：晴 / 小雨") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            // 穿搭
            SectionTitle(icon = { Icon(Icons.Outlined.Checkroom, null, modifier = Modifier.size(18.dp)) },
                text = "穿搭")
            OutlinedTextField(
                value = outfit,
                onValueChange = { outfit = it },
                label = { Text("如：短袖 + 短裤 + 缓震跑鞋") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = {
                val last = viewModel.lastOutfit()
                if (last.isNullOrBlank()) toast("还没有历史穿搭")
                else outfit = last
            }) { Text("填入上次穿搭") }

            // 体感
            SectionTitle(icon = { Icon(Icons.Outlined.Favorite, null, modifier = Modifier.size(18.dp)) },
                text = "本次体感")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..5).forEach { s ->
                    val selected = s == score
                    OutlinedButton(
                        onClick = { score = s },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            "$s",
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
            Text(
                when (score) {
                    1 -> "1 很差：很不舒服"
                    2 -> "2 较差：有点难受"
                    3 -> "3 一般：正常"
                    4 -> "4 不错：挺舒服"
                    else -> "5 极佳：状态很好"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("体感备注，如：前两公里有点冷，后来刚好") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(24.dp))
        }
    }

    if (pendingDelete) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingDelete = false },
            title = { Text("删除这条记录？") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(record.id)
                    pendingDelete = false
                    onBack()
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun SectionTitle(icon: @Composable () -> Unit, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        icon()
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun NumField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Decimal,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier,
    )
}

private fun trimNum(v: Double): String =
    if (v == v.toLong().toDouble()) v.toLong().toString() else "%.1f".format(v)

private fun fetchWeather(
    scope: kotlinx.coroutines.CoroutineScope,
    cityQuery: String,
    useGps: Boolean,
    timeMillis: Long,
    onFetching: (Boolean) -> Unit,
    onResult: (label: String, snap: com.rundiary.app.weather.WeatherSnapshot?) -> Unit,
    context: android.content.Context,
) {
    onFetching(true)
    scope.launch {
        val result = withContext(Dispatchers.IO) {
            var label = ""
            var snap: com.rundiary.app.weather.WeatherSnapshot? = null

            if (useGps) {
                val loc = LocationProvider.getCurrentLocation(context)
                if (loc != null) {
                    // 城市名自动反向解析
                    label = WeatherService.reverseGeocode(loc.latitude, loc.longitude) ?: ""
                    snap = WeatherService.fetchWeather(loc.latitude, loc.longitude, timeMillis)
                }
            }
            if (snap == null && cityQuery.isNotBlank()) {
                val city = WeatherService.geocode(cityQuery)
                if (city != null) {
                    if (label.isBlank()) label = city.label
                    snap = WeatherService.fetchWeather(city.latitude, city.longitude, timeMillis)
                }
            }
            label to snap
        }
        onFetching(false)
        val (label, snap) = result
        onResult(label, snap)
    }
}
