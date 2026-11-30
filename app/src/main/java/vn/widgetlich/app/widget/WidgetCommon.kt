package vn.widgetlich.app.widget

import android.content.Context
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.glance.appwidget.updateAll
import java.time.LocalDate
import vn.widgetlich.app.R
import vn.widgetlich.app.data.SettingsRepository
import vn.widgetlich.app.data.WidgetStyle
import vn.widgetlich.app.ui.theme.Palette

/** Bộ màu dùng cho widget theo cài đặt của người dùng. */
fun widgetPalette(context: Context): Palette {
    val palette = SettingsRepository.get(context).settings.value.palette
    return if (palette == Palette.DYNAMIC && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) Palette.RED else palette
}

/** Giao diện widget: nền, màu chữ theo kiểu Màu / Kính mờ / Trong suốt. */
data class WidgetLook(
    /** Nền cho widget chữ trắng (hôm nay, ngày gọn, đếm ngược, đồng hồ...). */
    @DrawableRes val background: Int,
    /** Nền cho widget dạng lưới (tháng, tuần). */
    @DrawableRes val gridBackground: Int,
    @DrawableRes val cell: Int,
    val ink: Color,
    val muted: Color,
    val faded: Color,
    val accent: Color,
    val sundayFirst: Boolean,
)

fun widgetLook(context: Context): WidgetLook {
    val settings = SettingsRepository.get(context).settings.value
    val palette = widgetPalette(context)
    return when (settings.widgetStyle) {
        WidgetStyle.COLOR -> WidgetLook(
            background = palette.widgetBackground,
            gridBackground = R.drawable.widget_month_bg,
            cell = palette.widgetCell,
            ink = Color(0xFF231918),
            muted = Color(0xFF857370),
            faded = Color(0x55231918),
            accent = palette.gradientStart,
            sundayFirst = settings.sundayFirst,
        )
        WidgetStyle.GLASS, WidgetStyle.TRANSPARENT -> {
            val bg = if (settings.widgetStyle == WidgetStyle.GLASS) R.drawable.widget_bg_glass else R.drawable.widget_bg_transparent
            WidgetLook(
                background = bg,
                gridBackground = bg,
                cell = palette.widgetCell,
                ink = Color.White,
                muted = Color(0xCCFFFFFF),
                faded = Color(0x66FFFFFF),
                accent = Color(0xFFFF8A80),
                sundayFirst = settings.sundayFirst,
            )
        }
    }
}

/** Ngày đầu tuần chứa [date]. */
fun startOfWeek(date: LocalDate, sundayFirst: Boolean): LocalDate =
    date.minusDays((if (sundayFirst) date.dayOfWeek.value % 7 else date.dayOfWeek.value - 1).toLong())

/** Làm mới tất cả widget (sau khi đổi màu, thêm sự kiện, sang ngày mới...). */
suspend fun updateAllWidgets(context: Context) {
    val app = context.applicationContext
    runCatching { TodayWidget().updateAll(app) }
    runCatching { MonthWidget().updateAll(app) }
    runCatching { CompactWidget().updateAll(app) }
    runCatching { WeekWidget().updateAll(app) }
    runCatching { CountdownWidget().updateAll(app) }
    runCatching { ClockWidgetProvider.updateAll(app) }
    runCatching { FlipWidgetProvider.updateAll(app) }
    runCatching { PhotoWidgetProvider.updateAll(app) }
}
