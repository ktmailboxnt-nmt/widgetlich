package vn.widgetlich.app.work

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.time.LocalDateTime
import vn.widgetlich.app.MainActivity
import vn.widgetlich.app.R
import vn.widgetlich.app.data.EventRepository
import vn.widgetlich.app.data.daysBetween
import vn.widgetlich.app.data.toDayInfo
import vn.widgetlich.app.data.weekdayName

/** Kiểm tra sự kiện mỗi ngày một lần và gửi thông báo. */
object Notifier {
    private const val CHANNEL_ID = "events"
    private const val KEY_LAST_NOTIFIED = "last_notified_day"
    private const val MORNING_HOUR = 6

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        manager.createNotificationChannel(channel)
    }

    fun checkAndNotify(context: Context) {
        val now = LocalDateTime.now()
        if (now.hour < MORNING_HOUR) return
        val today = now.toLocalDate()
        val prefs = context.getSharedPreferences(EventRepository.PREFS, Context.MODE_PRIVATE)
        if (prefs.getLong(KEY_LAST_NOTIFIED, Long.MIN_VALUE) == today.toEpochDay()) return

        val repo = EventRepository.get(context)
        val messages = mutableListOf<Pair<String, String>>()

        for (event in repo.events.value) {
            val next = event.nextOccurrence(today)
            val days = daysBetween(today, next)
            val when_ = "${next.weekdayName()}, ${next.dayOfMonth}/${next.monthValue} · ${event.dateLabel}"
            if (days == 0L) {
                messages += "${event.type.emoji} Hôm nay: ${event.title}" to when_
            } else if (event.remindDaysBefore > 0 && days == event.remindDaysBefore.toLong()) {
                messages += "${event.type.emoji} Còn $days ngày: ${event.title}" to when_
            }
        }

        val info = today.toDayInfo()
        info.holidays.forEach { messages += "🎉 ${it.name}" to "Hôm nay, ${info.lunarLongText}" }

        if (repo.lunarReminder.value) {
            val tomorrow = today.plusDays(1).toDayInfo()
            when (info.lunar.day) {
                1 -> messages += "🌑 Hôm nay mùng 1" to "${info.lunarLongText} · Ngày ${info.dayCanChi}"
                15 -> messages += "🌕 Hôm nay ngày Rằm" to "${info.lunarLongText} · Ngày ${info.dayCanChi}"
            }
            when (tomorrow.lunar.day) {
                1 -> messages += "🪔 Ngày mai mùng 1" to "Chuẩn bị hương hoa cho ${tomorrow.lunarLongText}"
                15 -> messages += "🪔 Ngày mai là Rằm" to "Chuẩn bị hương hoa cho ${tomorrow.lunarLongText}"
            }
        }

        messages.forEachIndexed { index, (title, body) ->
            notify(context, (today.toEpochDay() % 100_000).toInt() * 20 + index, title, body)
        }
        prefs.edit().putLong(KEY_LAST_NOTIFIED, today.toEpochDay()).apply()
    }

    @SuppressLint("MissingPermission")
    private fun notify(context: Context, id: Int, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id, notification) }
    }
}
