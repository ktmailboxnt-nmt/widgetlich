package vn.widgetlich.app.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import android.content.ContentUris
import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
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
import vn.widgetlich.app.data.DeviceEvent
import vn.widgetlich.app.data.weatherIcon
import vn.widgetlich.app.data.weatherLabel
import vn.widgetlich.app.ui.components.Fireworks
import vn.widgetlich.app.ui.components.SkyBackground
import vn.widgetlich.app.ui.components.rememberCurrentHour
import vn.widgetlich.app.ui.tet.LixiRain
import vn.widgetlich.app.ui.tet.TetGradient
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
    deviceEvents: List<DeviceEvent>,
    animate: Boolean,
    skyHero: Boolean,
    tetActive: Boolean,
    onSaveNote: (String) -> Unit,
    onAddEvent: () -> Unit,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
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
            sky = skyHero && date == today,
            tet = tetActive,
            onPrevDay = onPrevDay,
            onNextDay = onNextDay,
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

        if (deviceEvents.isNotEmpty()) DeviceEventsCard(deviceEvents)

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

/**
 * Thẻ ngày kiểu tờ lịch bloc: vuốt trái/phải để sang ngày khác, tờ lịch lật lên
 * quanh mép trên như lịch treo tường. Nền: bầu trời theo giờ (hôm nay), màu Tết
 * hoặc màu chủ đề, kèm hiệu ứng theo mùa.
 */
@Composable
private fun HeroCard(
    info: DayInfo,
    relative: String,
    weatherText: String?,
    animate: Boolean,
    sky: Boolean,
    tet: Boolean,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
) {
    var shown by remember { mutableStateOf(info) }
    var shownRelative by remember { mutableStateOf(relative) }
    var shownWeather by remember { mutableStateOf(weatherText) }
    val rotation = remember { Animatable(0f) }
    val density = LocalDensity.current

    LaunchedEffect(info.jd) {
        if (shown.jd == info.jd || !animate) {
            shown = info
        } else {
            val forward = info.jd > shown.jd
            rotation.animateTo(if (forward) -90f else 90f, tween(170))
            shown = info
            shownRelative = relative
            shownWeather = weatherText
            rotation.snapTo(if (forward) 90f else -90f)
            rotation.animateTo(0f, tween(260))
        }
        shownRelative = relative
        shownWeather = weatherText
    }
    LaunchedEffect(relative, weatherText) {
        if (shown.jd == info.jd) {
            shownRelative = relative
            shownWeather = weatherText
        }
    }

    var drag by remember { mutableFloatStateOf(0f) }
    val prev by rememberUpdatedState(onPrevDay)
    val next by rememberUpdatedState(onNextDay)
    val threshold = with(density) { 70.dp.toPx() }

    Box(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationX = rotation.value
                cameraDistance = 14f * density.density
                transformOrigin = TransformOrigin(0.5f, 0f)
                translationX = drag * 0.25f
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            drag > threshold -> prev()
                            drag < -threshold -> next()
                        }
                        drag = 0f
                    },
                    onDragCancel = { drag = 0f },
                ) { _, delta -> drag += delta }
            }
            .clip(RoundedCornerShape(28.dp))
            .background(if (tet) TetGradient else AppColors.heroGradient),
    ) {
        HeroContent(shown, shownRelative, shownWeather, animate, sky, tet)
    }
}

@Composable
private fun BoxScope.HeroContent(
    info: DayInfo,
    relative: String,
    weatherText: String?,
    animate: Boolean,
    sky: Boolean,
    tet: Boolean,
) {
    val white = Color.White
    val soft = Color.White.copy(alpha = 0.85f)
    val season = remember(info) { seasonOf(info.lunar) }
    val age = remember(info) { LunarCalendar.moonAge(info.jd) }
    val isTetDay = info.lunar.month == 1 && info.lunar.day <= 3 && !info.lunar.isLeap
    if (sky) SkyBackground(rememberCurrentHour(), Modifier.matchParentSize(), animate)
    if (animate) {
        when {
            tet -> LixiRain(Modifier.matchParentSize(), count = 8)
            !sky -> SeasonalParticles(season, Modifier.matchParentSize())
        }
        if (isTetDay) Fireworks(Modifier.matchParentSize())
    }
    Row(
        Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("${info.dayOfWeekName} · $relative", color = soft, style = MaterialTheme.typography.titleSmall)
            Text(
                "${info.solar.day}",
                color = white,
                fontSize = 64.sp,
                lineHeight = 68.sp,
                fontWeight = FontWeight.Bold,
            )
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
    Text(
        "‹ vuốt để đổi ngày ›",
        color = soft.copy(alpha = 0.6f),
        style = MaterialTheme.typography.labelSmall,
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
    )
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

@Composable
private fun DeviceEventsCard(events: List<DeviceEvent>) {
    val context = LocalContext.current
    SectionCard(title = "📅 Google Lịch") {
        events.forEach { e ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, e.eventId)
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .width(4.dp)
                        .height(38.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(e.color)),
                )
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(e.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        listOf(e.timeLabel(), e.location, e.calendarName).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
