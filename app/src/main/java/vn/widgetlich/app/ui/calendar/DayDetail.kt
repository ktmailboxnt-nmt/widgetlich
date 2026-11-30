package vn.widgetlich.app.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import vn.widgetlich.app.data.UserEvent
import vn.widgetlich.app.data.WeatherData
import vn.widgetlich.app.data.weatherIcon
import vn.widgetlich.app.data.weatherLabel
import vn.widgetlich.app.ui.components.Fireworks
import vn.widgetlich.app.ui.components.MoonIcon
import vn.widgetlich.app.ui.components.SeasonalParticles
import vn.widgetlich.app.ui.components.seasonOf
import vn.widgetlich.lunar.LunarCalendar
import vn.widgetlich.app.data.relativeText
import vn.widgetlich.app.ui.components.InfoRow
import vn.widgetlich.app.ui.components.Pill
import vn.widgetlich.app.ui.components.SectionCard
import vn.widgetlich.app.ui.theme.AppColors
import vn.widgetlich.lunar.DayInfo

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayDetail(
    info: DayInfo,
    today: LocalDate,
    events: List<UserEvent>,
    birthYear: Int?,
    note: String?,
    weather: WeatherData?,
    animate: Boolean,
    onSaveNote: (String) -> Unit,
    onAddEvent: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val date = LocalDate.of(info.solar.year, info.solar.month, info.solar.day)
    Column(
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val dayWeather = weather?.forDate(date)
        HeroCard(
            info = info,
            relative = relativeText(today, date),
            weatherText = when {
                weather == null -> null
                date == today -> "${weatherIcon(weather.currentCode)} ${"%.0f".format(weather.currentTemp)}°"
                dayWeather != null -> "${weatherIcon(dayWeather.code)} ${"%.0f".format(dayWeather.min)}–${"%.0f".format(dayWeather.max)}°"
                else -> null
            },
            animate = animate,
        )
        if (weather != null && dayWeather != null) {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(weatherIcon(dayWeather.code), fontSize = 32.sp)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(
                            "${weatherLabel(dayWeather.code)} · ${"%.0f".format(dayWeather.min)}–${"%.0f".format(dayWeather.max)}°C",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            "${weather.place} · Khả năng mưa ${dayWeather.rainChance}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        val holidays = info.holidays
        if (holidays.isNotEmpty() || events.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                holidays.forEach {
                    Pill(
                        "🎉 ${it.name}${if (it.isDayOff) " · nghỉ lễ" else ""}",
                        container = cs.primaryContainer,
                        content = cs.onPrimaryContainer,
                    )
                }
                events.forEach {
                    Pill(
                        "${it.type.emoji} ${it.title}",
                        container = cs.secondaryContainer,
                        content = cs.onSecondaryContainer,
                    )
                }
            }
        }

        SectionCard(title = "Lịch vạn niên") {
            val star = info.dayStar
            InfoRow("Ngày", info.dayCanChi)
            InfoRow("Tháng", info.monthCanChi)
            InfoRow("Năm", "${info.yearCanChi} (${info.zodiacAnimal})")
            InfoRow(
                "Trực nhật",
                "${star.name} · ${if (star.isLucky) "Hoàng đạo" else "Hắc đạo"}",
                valueColor = if (star.isLucky) AppColors.lucky() else AppColors.holiday(),
            )
            InfoRow("Tiết khí", info.solarTermStart?.let { "Bắt đầu $it" } ?: info.solarTerm)
            InfoRow("Mặt trăng", "${info.moonPhase.emoji} ${info.moonPhase.label}")
        }

        AlmanacCard(info, birthYear)

        NoteCard(note, onSaveNote)

        SectionCard(title = "💬 Lời hay mỗi ngày") {
            Text(
                "“${info.proverb}”",
                style = MaterialTheme.typography.bodyLarge,
                fontStyle = FontStyle.Italic,
            )
        }

        SectionCard(title = "Giờ hoàng đạo") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                info.luckyHours.forEach {
                    Pill(
                        "${it.chi} (${it.range}h)",
                        container = cs.tertiaryContainer,
                        content = cs.onTertiaryContainer,
                    )
                }
            }
        }

        OutlinedButton(onClick = onAddEvent, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text("  Thêm nhắc nhở cho ngày này")
        }
    }
}

@Composable
private fun HeroCard(info: DayInfo, relative: String, weatherText: String?, animate: Boolean) {
    val white = Color.White
    val soft = Color.White.copy(alpha = 0.85f)
    val season = remember(info) { seasonOf(info.lunar) }
    val age = remember(info) { LunarCalendar.moonAge(info.jd) }
    val isTetDay = info.lunar.month == 1 && info.lunar.day <= 3 && !info.lunar.isLeap
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(AppColors.heroGradient),
    ) {
        if (animate) {
            SeasonalParticles(season, Modifier.matchParentSize())
            if (isTetDay) Fireworks(Modifier.matchParentSize())
        }
        Row(
            Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("${info.dayOfWeekName} · $relative", color = soft, style = MaterialTheme.typography.titleSmall)
                AnimatedContent(
                    targetState = info.solar.day,
                    transitionSpec = {
                        (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut())
                    },
                    label = "solarDay",
                ) { day ->
                    Text(
                        "$day",
                        color = white,
                        fontSize = 64.sp,
                        lineHeight = 68.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text("Tháng ${info.solar.month}, ${info.solar.year}", color = soft, style = MaterialTheme.typography.titleMedium)
                if (weatherText != null) {
                    Box(
                        Modifier
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.22f))
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                    ) { Text(weatherText, color = white, style = MaterialTheme.typography.labelLarge) }
                }
            }
            Box(
                Modifier
                    .padding(horizontal = 14.dp)
                    .width(1.dp)
                    .height(100.dp)
                    .background(white.copy(alpha = 0.35f)),
            )
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                MoonIcon(age, 34.dp, animate = animate)
                Text(
                    "${info.lunar.day}",
                    color = white,
                    fontSize = 44.sp,
                    lineHeight = 48.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text("Tháng ${info.lunarMonthName}", color = soft, style = MaterialTheme.typography.titleSmall)
                Text("Năm ${info.yearCanChi}", color = soft, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun NoteCard(note: String?, onSave: (String) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    SectionCard(title = "📝 Ghi chú") {
        if (note.isNullOrBlank()) {
            Text(
                "Chưa có ghi chú cho ngày này.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(note, style = MaterialTheme.typography.bodyLarge)
        }
        TextButton(onClick = { editing = true }) { Text(if (note.isNullOrBlank()) "+ Viết ghi chú" else "Sửa ghi chú") }
    }
    if (editing) {
        var text by remember { mutableStateOf(note ?: "") }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Ghi chú") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                    placeholder = { Text("Hôm nay có gì đáng nhớ?") },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSave(text)
                    editing = false
                }) { Text("Lưu") }
            },
            dismissButton = {
                TextButton(onClick = {
                    if (!note.isNullOrBlank()) onSave("")
                    editing = false
                }) { Text(if (note.isNullOrBlank()) "Huỷ" else "Xoá") }
            },
        )
    }
}
