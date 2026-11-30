package vn.widgetlich.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.time.LocalDate
import vn.widgetlich.app.MainActivity
import vn.widgetlich.app.data.EventRepository
import vn.widgetlich.app.data.daysBetween
import vn.widgetlich.app.data.nextTet
import vn.widgetlich.app.data.toDayInfo
import vn.widgetlich.app.ui.theme.Palette
import vn.widgetlich.lunar.CanChi
import vn.widgetlich.lunar.DayInfo

private val White = ColorProvider(Color.White)
private val Soft = ColorProvider(Color(0xE6FFFFFF))
private val Ink = Color(0xFF231918)
private val Muted = Color(0xFF857370)

// ---------------------------------------------------------------- Ngày gọn (2×2)

class CompactWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val info = LocalDate.now().toDayInfo()
        val palette = widgetPalette(context)
        provideContent { CompactContent(info, palette) }
    }
}

class CompactWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CompactWidget()
}

@Composable
private fun CompactContent(info: DayInfo, palette: Palette) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(palette.widgetBackground))
            .padding(12.dp)
            .clickable(actionStartActivity<MainActivity>()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(info.dayOfWeekName, style = TextStyle(color = Soft, fontSize = 13.sp, fontWeight = FontWeight.Medium))
        Text(
            "${info.solar.day}",
            style = TextStyle(color = White, fontSize = 48.sp, fontWeight = FontWeight.Bold),
        )
        Text("Tháng ${info.solar.month}", style = TextStyle(color = Soft, fontSize = 12.sp))
        Spacer(GlanceModifier.height(4.dp))
        Text(
            "${info.moonPhase.emoji} ${info.lunar.day}/${info.lunar.month} âm",
            style = TextStyle(color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold),
        )
    }
}

// ---------------------------------------------------------------- Lịch tuần (4×1)

class WeekWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today = LocalDate.now()
        val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
        val days = List(7) { i ->
            val d = monday.plusDays(i.toLong())
            d to d.toDayInfo()
        }
        val palette = widgetPalette(context)
        provideContent { WeekContent(today, days, palette) }
    }
}

class WeekWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeekWidget()
}

@Composable
private fun WeekContent(today: LocalDate, days: List<Pair<LocalDate, DayInfo>>, palette: Palette) {
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(vn.widgetlich.app.R.drawable.widget_month_bg))
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        days.forEach { (date, info) ->
            val isToday = date == today
            val isRed = info.dayOfWeekIndex == 6 || info.holidays.any { it.isDayOff }
            val base = GlanceModifier.defaultWeight().fillMaxHeight()
            Column(
                modifier = if (isToday) base.background(ImageProvider(palette.widgetCell)) else base,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    DayInfo.WEEKDAYS_SHORT[info.dayOfWeekIndex],
                    style = TextStyle(
                        color = ColorProvider(if (isToday) Color(0xDDFFFFFF) else Muted),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                    ),
                )
                Text(
                    "${date.dayOfMonth}",
                    style = TextStyle(
                        color = ColorProvider(
                            when {
                                isToday -> Color.White
                                isRed -> palette.gradientStart
                                else -> Ink
                            },
                        ),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    ),
                )
                Text(
                    if (info.lunar.day == 1) info.lunarShort else "${info.lunar.day}",
                    style = TextStyle(
                        color = ColorProvider(if (isToday) Color(0xDDFFFFFF) else Muted),
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                    ),
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Đếm ngược (2×2)

private data class Countdown(val title: String, val emoji: String, val date: LocalDate, val days: Long)

class CountdownWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today = LocalDate.now()
        val (tet, lunarYear) = nextTet(today)
        val candidates = mutableListOf(
            Countdown("Tết ${CanChi.yearName(lunarYear)}", "🧧", tet, daysBetween(today, tet)),
        )
        EventRepository.get(context).events.value.forEach {
            val next = it.nextOccurrence(today)
            candidates += Countdown(it.title, it.type.emoji, next, daysBetween(today, next))
        }
        val target = candidates.minBy { it.days }
        val palette = widgetPalette(context)
        provideContent { CountdownContent(target, palette) }
    }
}

class CountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CountdownWidget()
}

@Composable
private fun CountdownContent(target: Countdown, palette: Palette) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(palette.widgetBackground))
            .padding(12.dp)
            .clickable(actionStartActivity<MainActivity>()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "${target.emoji} ${target.title}",
            style = TextStyle(color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
            maxLines = 2,
        )
        if (target.days == 0L) {
            Text("Hôm nay!", style = TextStyle(color = White, fontSize = 30.sp, fontWeight = FontWeight.Bold))
        } else {
            Text("Còn", style = TextStyle(color = Soft, fontSize = 12.sp))
            Text(
                "${target.days}",
                style = TextStyle(color = White, fontSize = 40.sp, fontWeight = FontWeight.Bold),
            )
            Text("ngày", style = TextStyle(color = Soft, fontSize = 12.sp))
        }
        Text(
            "${target.date.dayOfMonth}/${target.date.monthValue}/${target.date.year}",
            style = TextStyle(color = Soft, fontSize = 11.sp),
        )
    }
}
