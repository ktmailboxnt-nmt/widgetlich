package vn.widgetlich.app.widget

import android.content.Context
import android.os.Build
import androidx.glance.appwidget.updateAll
import vn.widgetlich.app.data.SettingsRepository
import vn.widgetlich.app.ui.theme.Palette

/** Bộ màu dùng cho widget theo cài đặt của người dùng. */
fun widgetPalette(context: Context): Palette {
    val palette = SettingsRepository.get(context).settings.value.palette
    return if (palette == Palette.DYNAMIC && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) Palette.RED else palette
}

/** Làm mới tất cả widget (sau khi đổi màu, thêm sự kiện, sang ngày mới...). */
suspend fun updateAllWidgets(context: Context) {
    val app = context.applicationContext
    runCatching { TodayWidget().updateAll(app) }
    runCatching { MonthWidget().updateAll(app) }
    runCatching { CompactWidget().updateAll(app) }
    runCatching { WeekWidget().updateAll(app) }
    runCatching { CountdownWidget().updateAll(app) }
}
