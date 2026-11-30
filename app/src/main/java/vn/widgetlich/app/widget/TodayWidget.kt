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
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.time.LocalDate
import vn.widgetlich.app.MainActivity
import vn.widgetlich.app.ui.theme.Palette
import vn.widgetlich.app.data.toDayInfo
import vn.widgetlich.lunar.DayInfo

/** Widget "Lịch hôm nay": ngày dương, ngày âm, Can Chi và ngày lễ. */
class TodayWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val info = LocalDate.now().toDayInfo()
        val palette = widgetPalette(context)
        provideContent { TodayContent(info, palette) }
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}

@Composable
private fun TodayContent(info: DayInfo, palette: Palette) {
    val white = ColorProvider(Color.White)
    val soft = ColorProvider(Color(0xE6FFFFFF))
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(palette.widgetBackground))
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    info.dayOfWeekName,
                    style = TextStyle(color = white, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                )
                Text(
                    "${info.solar.day}",
                    style = TextStyle(color = white, fontSize = 44.sp, fontWeight = FontWeight.Bold),
                )
                Text(
                    "Tháng ${info.solar.month}, ${info.solar.year}",
                    style = TextStyle(color = soft, fontSize = 12.sp),
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(info.moonPhase.emoji, style = TextStyle(fontSize = 20.sp))
                Text(
                    "${info.lunar.day}/${info.lunar.month}",
                    style = TextStyle(color = white, fontSize = 28.sp, fontWeight = FontWeight.Bold),
                )
                Text("Âm lịch", style = TextStyle(color = soft, fontSize = 12.sp))
            }
        }
        Spacer(GlanceModifier.height(6.dp))
        Text(
            "Ngày ${info.dayCanChi} · Năm ${info.yearCanChi}",
            style = TextStyle(color = soft, fontSize = 12.sp),
            maxLines = 1,
        )
        val holiday = info.holidays.firstOrNull()
        if (holiday != null) {
            Text(
                "🎉 ${holiday.name}",
                style = TextStyle(color = white, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
}
