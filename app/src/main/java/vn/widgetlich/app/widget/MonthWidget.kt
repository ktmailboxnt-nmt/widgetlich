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
import vn.widgetlich.app.ui.theme.Palette

/** Widget "Lịch tháng": lưới tháng có ngày âm. */
class MonthWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today = LocalDate.now()
        val ym = YearMonth.from(today)
        val first = ym.atDay(1)
        val start = first.minusDays((first.dayOfWeek.value - 1).toLong())
        val cells = List(42) { i ->
            val date = start.plusDays(i.toLong())
            date to date.toDayInfo()
        }
        val todayInfo = today.toDayInfo()
        val palette = widgetPalette(context)
        provideContent { MonthContent(ym, today, todayInfo, cells, palette) }
    }
}

class MonthWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MonthWidget()
}

private val Red = Color(0xFFC62828)
private val Ink = Color(0xFF231918)
private val Muted = Color(0xFF857370)
private val Faded = Color(0x55231918)

@Composable
private fun MonthContent(
    ym: YearMonth,
    today: LocalDate,
    todayInfo: DayInfo,
    cells: List<Pair<LocalDate, DayInfo>>,
    palette: Palette,
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_month_bg))
            .padding(12.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Tháng ${ym.monthValue}/${ym.year}",
                style = TextStyle(color = ColorProvider(palette.gradientStart), fontSize = 16.sp, fontWeight = FontWeight.Bold),
                modifier = GlanceModifier.defaultWeight(),
            )
            Text(
                "Âm: ${todayInfo.lunarShort} · ${todayInfo.yearCanChi}",
                style = TextStyle(color = ColorProvider(Muted), fontSize = 12.sp),
            )
        }
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            DayInfo.WEEKDAYS_SHORT.forEachIndexed { index, name ->
                Text(
                    name,
                    modifier = GlanceModifier.defaultWeight(),
                    style = TextStyle(
                        color = ColorProvider(if (index == 6) Red else Muted),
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
                        palette = palette,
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
    palette: Palette,
) {
    val isRed = info.dayOfWeekIndex == 6 || info.holidays.any { it.isDayOff }
    val solarColor = when {
        isToday -> Color.White
        !inMonth -> Faded
        isRed -> Red
        else -> Ink
    }
    val lunarColor = when {
        isToday -> Color(0xDDFFFFFF)
        !inMonth -> Faded
        info.lunar.day == 1 || info.lunar.day == 15 -> Red
        else -> Muted
    }
    val base = GlanceModifier.defaultWeight().fillMaxHeight()
    Column(
        modifier = if (isToday) base.background(ImageProvider(palette.widgetCell)) else base,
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
