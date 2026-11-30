package vn.widgetlich.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import vn.widgetlich.app.data.CalendarSync
import vn.widgetlich.app.data.WeatherRepository
import vn.widgetlich.app.status.StatusBarLunar
import vn.widgetlich.app.widget.updateAllWidgets

/** Chạy định kỳ và lúc nửa đêm: cập nhật thời tiết, làm mới widget, hẹn giờ thông báo. */
class DailyWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        runCatching { WeatherRepository.get(applicationContext).refresh(maxAgeMs = 2 * 60 * 60 * 1000L) }
        updateAllWidgets(applicationContext)
        Notifier.plan(applicationContext)
        runCatching { StatusBarLunar.update(applicationContext) }
        runCatching { CalendarSync.syncIfNeeded(applicationContext) }
        scheduleMidnight(applicationContext)
        return Result.success()
    }

    companion object {
        private const val NAME = "daily"
        private const val MIDNIGHT = "midnight"
        private const val NOW = "daily-now"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<DailyWorker>(3, TimeUnit.HOURS).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
            scheduleMidnight(context)
        }

        /** Chạy lại ngay (ví dụ sau khi thêm / sửa sự kiện). */
        fun runNow(context: Context) {
            WorkManager.getInstance(context)
                .enqueueUniqueWork(NOW, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<DailyWorker>().build())
        }

        private fun scheduleMidnight(context: Context) {
            val next = LocalDate.now().plusDays(1).atTime(0, 1)
            val delay = Duration.between(LocalDateTime.now(), next).toMillis().coerceAtLeast(60_000)
            val request = OneTimeWorkRequestBuilder<DailyWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .build()
            // Mỗi ngày một tên riêng để không huỷ nhầm chính lần chạy hiện tại.
            WorkManager.getInstance(context).enqueueUniqueWork("$MIDNIGHT-$next", ExistingWorkPolicy.KEEP, request)
        }
    }
}

/** Gửi một thông báo đã hẹn giờ. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val key = inputData.getString("key") ?: return Result.success()
        Notifier.deliver(
            applicationContext,
            key,
            inputData.getString("title").orEmpty(),
            inputData.getString("body").orEmpty(),
        )
        return Result.success()
    }
}
