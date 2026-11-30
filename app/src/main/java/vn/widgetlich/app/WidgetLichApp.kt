package vn.widgetlich.app

import android.app.Application
import vn.widgetlich.app.work.DailyWorker
import vn.widgetlich.app.work.Notifier

class WidgetLichApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifier.ensureChannel(this)
        DailyWorker.schedule(this)
    }
}
