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
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.time.LocalDate
import java.time.YearMonth
import vn.widgetlich.app.MainActivity
import vn.widgetlich.app.R
import vn.widgetlich.app.data.toDayInfo
import vn.widgetlich.lunar.DayInfo

/** Widget "Lịch tháng": lưới tháng có ngày âm. */
class MonthWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today = LocalDate.now()
        val ym = YearMonth.from(today)
        val first = ym.atDay(1)
        val look = widgetLook(context)
        val start = startOfWeek(first, look.sundayFirst)
        val cells = List(42) { i ->
            val date = start.plusDays(i.toLong())
            date to date.toDayInfo()
        }
        val todayInfo = today.toDayInfo()
        provideContent { MonthContent(ym, today, todayInfo, cells, look) }
    }
}

class MonthWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MonthWidget()
}


@Composable
private fun MonthContent(
    ym: YearMonth,
    today: LocalDate,
    todayInfo: DayInfo,
    cells: List<Pair<LocalDate, DayInfo>>,
    look: WidgetLook,
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(look.gridBackground))
            .padding(12.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Tháng ${ym.monthValue}/${ym.year}",
                style = TextStyle(color = ColorProvider(look.accent), fontSize = 16.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.defaultWeight(),
            )
            Text(
                "Âm: ${todayInfo.lunarShort} · ${todayInfo.yearCanChi}",
                style = TextStyle(color = ColorProvider(look.muted), fontSize = 12.sp),
            )
        }
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            (if (look.sundayFirst) listOf(6, 0, 1, 2, 3, 4, 5) else (0..6).toList()).forEach { index ->
                Text(
                    DayInfo.WEEKDAYS_SHORT[index],
                    modifier = GlanceModifier.defaultWeight(),
                    style = TextStyle(
                        color = ColorProvider(if (index == 6) look.accent else look.muted),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                    ),
                )
            }
        }
        for (week in 0 until 6) {
            Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                for (dow in 0 until 7) {
                    val (date, info) = cells[week * 7 + dow]
                    DayCell(
                        date = date,
                        info = info,
                        inMonth = date.monthValue == ym.monthValue,
                        isToday = date == today,
                        look = look,
                    )
                }
            }
        }
    }
}

@Composable
private fun androidx.glance.layout.RowScope.DayCell(
    date: LocalDate,
    info: DayInfo,
    inMonth: Boolean,
    isToday: Boolean,
    look: WidgetLook,
) {
    val isRed = info.dayOfWeekIndex == 6 || info.holidays.any { it.isDayOff }
    val solarColor = when {
        isToday -> Color.White
        !inMonth -> look.faded
        isRed -> look.accent
        else -> look.ink
    }
    val lunarColor = when {
        isToday -> Color(0xDDFFFFFF)
        !inMonth -> look.faded
        info.lunar.day == 1 || info.lunar.day == 15 -> look.accent
        else -> look.muted
    }
    val base = GlanceModifier.defaultWeight().fillMaxHeight()
    Column(
        modifier = if (isToday) base.background(ImageProvider(look.cell)) else base,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "${date.dayOfMonth}",
            style = TextStyle(
                color = ColorProvider(solarColor),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
        )
        Text(
            if (info.lunar.day == 1) info.lunarShort else "${info.lunar.day}",
            style = TextStyle(
                color = ColorProvider(lunarColor),
                fontSize = 9.sp,
                textAlign = TextAlign.Center,
            ),
        )
    }
}
