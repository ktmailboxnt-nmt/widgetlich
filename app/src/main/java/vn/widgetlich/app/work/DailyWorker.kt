package vn.widgetlich.app.work

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import vn.widgetlich.app.widget.MonthWidget
import vn.widgetlich.app.widget.TodayWidget

/** Chạy định kỳ: làm mới widget và gửi thông báo nhắc sự kiện. */
class DailyWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        runCatching { TodayWidget().updateAll(applicationContext) }
        runCatching { MonthWidget().updateAll(applicationContext) }
        Notifier.checkAndNotify(applicationContext)
        return Result.success()
    }

    companion object {
        private const val NAME = "daily"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<DailyWorker>(3, TimeUnit.HOURS).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
