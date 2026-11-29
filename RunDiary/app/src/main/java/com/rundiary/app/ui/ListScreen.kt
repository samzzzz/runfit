package com.rundiary.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rundiary.app.data.RunRecord

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(
    viewModel: AppViewModel,
    onAdd: () -> Unit,
    onEdit: (RunRecord) -> Unit,
) {
    val records by viewModel.records.collectAsState()
    var pendingDelete by remember { mutableStateOf<RunRecord?>(null) }
    var query by remember { mutableStateOf("") }

    val visible = remember(records, query) {
        val q = query.trim()
        if (q.isEmpty()) records else records.filter { it.matchesQuery(q) }
    }

    val totalKm = visible.sumOf { it.distanceKm }
    val avgKm = if (visible.isEmpty()) 0.0 else totalKm / visible.size

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("跑步穿搭记录", fontWeight = FontWeight.Bold)
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAdd,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
            ) {
                Icon(Icons.Filled.Add, contentDescription = "新增记录")
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
        ) {
            StatsBar(count = visible.size, totalKm = totalKm, avgKm = avgKm)

            SearchField(query = query, onQueryChange = { query = it })

            when {
                records.isEmpty() -> EmptyState(
                    title = "还没有记录",
                    hint = "点右下角 + 记录这次跑步",
                )

                visible.isEmpty() -> EmptyState(
                    title = "没有匹配的记录",
                    hint = "试试体感温度（15 或 1-5）或衣服（短袖）",
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(visible, key = { it.id }) { record ->
                        RecordCard(
                            record = record,
                            onClick = { onEdit(record) },
                            onDelete = { pendingDelete = record },
                        )
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("删除这条记录？") },
            text = {
                Text("${Formats.date(target.dateTimeMillis)}  ${Formats.distance(target.distanceKm)}")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(target.id)
                    pendingDelete = null
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun StatsBar(count: Int, totalKm: Double, avgKm: Double) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            StatItem(value = "$count", label = "总次数")
            StatDivider()
            StatItem(value = "%.1f".format(totalKm), label = "总公里")
            StatDivider()
            StatItem(value = "%.2f".format(avgKm), label = "平均公里")
        }
    }
}

@Composable
private fun StatItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
    }
}

@Composable
private fun StatDivider() {
    Box(
        modifier = Modifier
            .height(36.dp)
            .width(1.dp)
            .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f)),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecordCard(record: RunRecord, onClick: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${Formats.dateShort(record.dateTimeMillis)} ${Formats.weekday(record.dateTimeMillis)} ${Formats.time(record.dateTimeMillis)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (record.locationLabel.isNotBlank()) {
                        Text(
                            record.locationLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        )
                    }
                }
                Text(
                    Formats.distance(record.distanceKm),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = "删除",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                WeatherChip(text = buildString {
                    if (record.weatherText.isNotBlank()) append(record.weatherText)
                })
                InfoChip(text = "温度 ${Formats.temp(record.temperatureC)}")
                InfoChip(text = "体感 ${Formats.temp(record.apparentTemperatureC)}")
                InfoChip(text = "湿度 ${Formats.humidity(record.humidityPercent)}")
                InfoChip(text = "风力 ${Formats.wind(record.windLevel)}")
                RatingChip(score = record.feelingScore)
            }

            if (record.outfit.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        "穿搭",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        modifier = Modifier.padding(end = 8.dp, top = 2.dp),
                    )
                    Text(
                        record.outfit,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (record.feelingNote.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        "体感",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        modifier = Modifier.padding(end = 8.dp, top = 2.dp),
                    )
                    Text(
                        record.feelingNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherChip(text: String) {
    if (text.isBlank()) return
    Box(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
private fun InfoChip(text: String) {
    Box(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
    }
}

@Composable
private fun RatingChip(score: Int) {
    val label = when (score) {
        1 -> "很差"
        2 -> "较差"
        3 -> "一般"
        4 -> "不错"
        else -> "极佳"
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Icon(
            Icons.Outlined.EmojiEvents,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(4.dp))
        Text("$score 分·$label", fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        placeholder = { Text("搜体感温度或穿搭", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Outlined.Close, contentDescription = "清除搜索")
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
    )
}

@Composable
private fun EmptyState(title: String, hint: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Outlined.DirectionsRun,
                contentDescription = null,
                modifier = Modifier.size(72.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
            )
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                hint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            )
        }
    }
}

/**
 * 搜索匹配：
 * - 文字匹配穿搭 / 天气 / 位置 / 备注
 * - 数字匹配体感温度：`15` 命中 15.0~15.9，`15.5` 精确到 0.05
 * - 范围匹配体感温度：`1-5` 命中 1.0~5.9，`-5--1` 命中 -5.0~-1.9，也支持 `1~5`、`1到5`
 * - 纯数字也匹配湿度（不匹配实测温度，只认体感温度）
 */
private fun RunRecord.matchesQuery(query: String): Boolean {
    val needle = query.trim()
    if (needle.isEmpty()) return true

    if (listOf(weatherText, locationLabel, outfit, feelingNote)
            .any { it.contains(needle, ignoreCase = true) }
    ) return true

    val temps = listOfNotNull(apparentTemperatureC)

    // 温度范围：1-5 / 1~5 / 1到5 / -5--1
    TempRange.matchEntire(needle)?.let { m ->
        val a = m.groupValues[1].toDoubleOrNull() ?: return@let
        val b = m.groupValues[2].toDoubleOrNull() ?: return@let
        val lo = minOf(a, b)
        val hi = maxOf(a, b)
        val hasDecimal = m.groupValues[1].contains('.') || m.groupValues[2].contains('.')
        return temps.any { t ->
            if (hasDecimal) t >= lo - 0.05 && t <= hi + 0.05
            else kotlin.math.floor(t) >= lo && kotlin.math.floor(t) <= hi
        }
    }

    val num = needle.toDoubleOrNull() ?: return false

    val tempHit = temps.any { t ->
        if (needle.contains('.')) kotlin.math.abs(t - num) < 0.05
        else kotlin.math.floor(t).toInt() == num.toInt()
    }
    if (tempHit) return true

    return humidityPercent != null && humidityPercent.toDouble() == num
}

/** 温度区间，如 1-5、1~5、1到5、-5--1、1.5-3.5 */
private val TempRange = Regex("""^(-?\d+(?:\.\d+)?)\s*(?:-|~|—|到|至)\s*(-?\d+(?:\.\d+)?)$""")


