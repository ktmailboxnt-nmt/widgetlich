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
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import vn.widgetlich.app.MainActivity
import vn.widgetlich.app.R
import vn.widgetlich.app.data.EventRepository
import vn.widgetlich.app.data.daysBetween
import vn.widgetlich.app.data.toDayInfo
import vn.widgetlich.app.data.weekdayName

/** Một lời nhắc cần gửi trong ngày. */
data class Reminder(val key: String, val time: LocalTime, val title: String, val body: String)

/** Lên lịch và gửi thông báo nhắc sự kiện. */
object Notifier {
    private const val CHANNEL_ID = "events"
    private const val KEY_NOTIFIED = "notified_keys"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        manager.createNotificationChannel(channel)
    }

    /** Các lời nhắc của ngày [today]. */
    fun remindersFor(context: Context, today: LocalDate): List<Reminder> {
        val repo = EventRepository.get(context)
        val result = mutableListOf<Reminder>()
        val dayKey = today.toEpochDay()

        for (event in repo.events.value) {
            val next = event.nextOccurrence(today) ?: continue
            val days = daysBetween(today, next)
            val time = LocalTime.of(event.remindHour, event.remindMinute)
            val nth = event.anniversaryNumber(next)?.let { " · giỗ lần thứ $it" } ?: ""
            val whenText = "${next.weekdayName()}, ${next.dayOfMonth}/${next.monthValue} · ${event.dateLabel}$nth"
            if (days == 0L) {
                result += Reminder("$dayKey:${event.id}:0", time, "${event.type.emoji} Hôm nay: ${event.title}", whenText)
            } else if (event.remindDaysBefore > 0 && days == event.remindDaysBefore.toLong()) {
                result += Reminder("$dayKey:${event.id}:$days", time, "${event.type.emoji} Còn $days ngày: ${event.title}", whenText)
            }
        }

        val info = today.toDayInfo()
        info.holidays.forEachIndexed { i, h ->
            result += Reminder("$dayKey:holiday:$i", LocalTime.of(7, 0), "🎉 ${h.name}", "Hôm nay, ${info.lunarLongText}")
        }

        if (repo.lunarReminder.value) {
            val tomorrow = today.plusDays(1).toDayInfo()
            val sixThirty = LocalTime.of(6, 30)
            when (info.lunar.day) {
                1 -> result += Reminder("$dayKey:lunar:1", sixThirty, "🌑 Hôm nay mùng 1", "${info.lunarLongText} · Ngày ${info.dayCanChi}")
                15 -> result += Reminder("$dayKey:lunar:15", sixThirty, "🌕 Hôm nay ngày Rằm", "${info.lunarLongText} · Ngày ${info.dayCanChi}")
            }
            when (tomorrow.lunar.day) {
                1 -> result += Reminder("$dayKey:lunar:t1", LocalTime.of(18, 0), "🪔 Ngày mai mùng 1", "Chuẩn bị hương hoa cho ${tomorrow.lunarLongText}")
                15 -> result += Reminder("$dayKey:lunar:t15", LocalTime.of(18, 0), "🪔 Ngày mai là Rằm", "Chuẩn bị hương hoa cho ${tomorrow.lunarLongText}")
            }
        }
        return result
    }

    /**
     * Gửi ngay các lời nhắc đã tới giờ, hẹn giờ cho các lời nhắc còn lại trong ngày.
     * Được gọi định kỳ, lúc nửa đêm và mỗi khi sự kiện thay đổi.
     */
    fun plan(context: Context) {
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        val prefs = context.getSharedPreferences(EventRepository.PREFS, Context.MODE_PRIVATE)
        val notified = prefs.getStringSet(KEY_NOTIFIED, emptySet())!!
            .filter { it.substringBefore(':').toLongOrNull() == today.toEpochDay() }
            .toMutableSet()
        val wm = WorkManager.getInstance(context)

        remindersFor(context, today).forEachIndexed { index, r ->
            if (r.key in notified) return@forEachIndexed
            val at = today.atTime(r.time)
            if (!at.isAfter(now)) {
                post(context, r.key.hashCode(), r.title, r.body)
                notified += r.key
            } else {
                val delay = Duration.between(now, at).toMillis()
                val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                    .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                    .setInputData(
                        Data.Builder()
                            .putString("key", r.key)
                            .putString("title", r.title)
                            .putString("body", r.body)
                            .build(),
                    )
                    .build()
                wm.enqueueUniqueWork("reminder-$index-${r.key}", ExistingWorkPolicy.REPLACE, request)
            }
        }
        prefs.edit().putStringSet(KEY_NOTIFIED, notified).apply()
    }

    /** Gửi một lời nhắc đã hẹn giờ (bỏ qua nếu đã gửi). */
    fun deliver(context: Context, key: String, title: String, body: String) {
        val prefs = context.getSharedPreferences(EventRepository.PREFS, Context.MODE_PRIVATE)
        val notified = prefs.getStringSet(KEY_NOTIFIED, emptySet())!!.toMutableSet()
        if (key in notified) return
        post(context, key.hashCode(), title, body)
        notified += key
        prefs.edit().putStringSet(KEY_NOTIFIED, notified).apply()
    }

    @SuppressLint("MissingPermission")
    private fun post(context: Context, id: Int, title: String, body: String) {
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
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id, notification) }
    }
}
