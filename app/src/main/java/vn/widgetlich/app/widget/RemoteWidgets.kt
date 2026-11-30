package vn.widgetlich.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDate
import vn.widgetlich.app.MainActivity
import vn.widgetlich.app.R
import vn.widgetlich.app.data.EventRepository
import vn.widgetlich.app.data.PhotoStore
import vn.widgetlich.app.data.WeatherRepository
import vn.widgetlich.app.data.daysBetween
import vn.widgetlich.app.data.nextTet
import vn.widgetlich.app.data.toDayInfo
import vn.widgetlich.app.data.weatherIcon
import vn.widgetlich.lunar.CanChi
import vn.widgetlich.lunar.DayRating

private fun openAppIntent(context: Context): PendingIntent = PendingIntent.getActivity(
    context,
    1,
    Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
)

private fun updateProvider(context: Context, cls: Class<*>, build: (Context) -> RemoteViews) {
    val manager = AppWidgetManager.getInstance(context)
    val ids = manager.getAppWidgetIds(ComponentName(context, cls))
    if (ids.isEmpty()) return
    val views = build(context)
    ids.forEach { manager.updateAppWidget(it, views) }
}

/** Widget "Đồng hồ lịch": đồng hồ chạy trực tiếp (TextClock), ngày dương, ngày âm, thời tiết. */
class ClockWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = build(context)
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    companion object {
        fun updateAll(context: Context) = updateProvider(context, ClockWidgetProvider::class.java, ::build)

        fun build(context: Context): RemoteViews {
            val info = LocalDate.now().toDayInfo()
            val look = widgetLook(context)
            val weather = WeatherRepository.get(context).weather.value
            val views = RemoteViews(context.packageName, R.layout.widget_clock)
            views.setInt(R.id.root, "setBackgroundResource", look.background)
            views.setTextViewText(R.id.date, "${info.dayOfWeekName}, ${info.solar.day}/${info.solar.month}/${info.solar.year}")
            views.setTextViewText(R.id.lunar, "🌙 ${info.lunarShort} âm · Ngày ${info.dayCanChi} · ${info.yearCanChi}")
            val extra = info.holidays.firstOrNull()?.let { "🎉 ${it.name}" }
                ?: "${if (info.rating == DayRating.GOOD) "✨" else "•"} ${info.rating.label} · ${info.dayStar.name}"
            views.setTextViewText(R.id.extra, extra)
            if (weather != null) {
                views.setTextViewText(R.id.weather, "${weatherIcon(weather.currentCode)} ${"%.0f".format(weather.currentTemp)}°")
                views.setTextViewText(R.id.place, weather.place)
            } else {
                views.setTextViewText(R.id.weather, info.moonPhase.emoji)
                views.setTextViewText(R.id.place, info.moonPhase.label)
            }
            views.setOnClickPendingIntent(R.id.root, openAppIntent(context))
            return views
        }
    }
}

/** Widget "Lịch xoay vòng": ViewFlipper tự lật giữa 5 thẻ thông tin. */
class FlipWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = build(context)
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    companion object {
        fun updateAll(context: Context) = updateProvider(context, FlipWidgetProvider::class.java, ::build)

        fun build(context: Context): RemoteViews {
            val today = LocalDate.now()
            val info = today.toDayInfo()
            val look = widgetLook(context)
            val views = RemoteViews(context.packageName, R.layout.widget_flip)
            views.setInt(R.id.root, "setBackgroundResource", look.background)

            // 1. Hôm nay
            views.setTextViewText(R.id.p1_title, "${info.dayOfWeekName}, ${info.solar.day}/${info.solar.month}")
            views.setTextViewText(R.id.p1_big, "${info.moonPhase.emoji} ${info.lunarLongText}")
            views.setTextViewText(R.id.p1_sub, "Ngày ${info.dayCanChi} · Năm ${info.yearCanChi}")

            // 2. Giờ hoàng đạo
            val hours = info.luckyHours
            views.setTextViewText(R.id.p2_title, "⏰ Giờ hoàng đạo")
            views.setTextViewText(R.id.p2_big, hours.take(3).joinToString(" · ") { it.chi })
            views.setTextViewText(R.id.p2_sub, hours.drop(3).joinToString(" · ") { it.chi })

            // 3. Ngày tốt xấu
            views.setTextViewText(R.id.p3_title, "Xem ngày")
            views.setTextViewText(
                R.id.p3_big,
                "${if (info.rating == DayRating.GOOD) "✨" else if (info.rating == DayRating.BAD) "⚠️" else "⚖️"} ${info.rating.label}",
            )
            views.setTextViewText(R.id.p3_sub, "${info.dayStar.name} · Trực ${info.truc.name} · Sao ${info.mansion.short}")

            // 4. Đếm ngược đến sự kiện gần nhất hoặc Tết
            val (tet, lunarYear) = nextTet(today)
            var title = "🧧 Tết ${CanChi.yearName(lunarYear)}"
            var target = tet
            EventRepository.get(context).events.value.forEach { e ->
                val next = e.nextOccurrence(today) ?: return@forEach
                if (next.isBefore(target)) {
                    target = next
                    title = "${e.type.emoji} ${e.title}"
                }
            }
            val days = daysBetween(today, target)
            views.setTextViewText(R.id.p4_title, title)
            views.setTextViewText(R.id.p4_big, if (days == 0L) "Hôm nay!" else "Còn $days ngày")
            views.setTextViewText(R.id.p4_sub, "${target.dayOfMonth}/${target.monthValue}/${target.year}")

            // 5. Lời hay
            views.setTextViewText(R.id.p5_title, "💬 Lời hay mỗi ngày")
            views.setTextViewText(R.id.p5_big, info.proverb)
            views.setTextViewText(R.id.p5_sub, "")

            views.setOnClickPendingIntent(R.id.root, openAppIntent(context))
            return views
        }
    }
}

/** Widget "Ảnh & lịch": ảnh của người dùng làm nền, đồng hồ chạy trực tiếp và ngày âm. */
class PhotoWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = build(context)
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    companion object {
        fun updateAll(context: Context) = updateProvider(context, PhotoWidgetProvider::class.java, ::build)

        fun build(context: Context): RemoteViews {
            val info = LocalDate.now().toDayInfo()
            val views = RemoteViews(context.packageName, R.layout.widget_photo)
            val photo = runCatching { PhotoStore.load(context) }.getOrNull()
            if (photo != null) {
                views.setImageViewBitmap(R.id.photo, photo)
                views.setViewVisibility(R.id.hint, View.GONE)
            } else {
                views.setImageViewResource(R.id.photo, widgetLook(context).background)
                views.setViewVisibility(R.id.hint, View.VISIBLE)
            }
            views.setTextViewText(R.id.date, "${info.dayOfWeekName}, ${info.solar.day}/${info.solar.month}/${info.solar.year}")
            views.setTextViewText(R.id.lunar, "${info.moonPhase.emoji} ${info.lunarShort} âm · ${info.yearCanChi}")
            views.setOnClickPendingIntent(R.id.root, openAppIntent(context))
            return views
        }
    }
}
