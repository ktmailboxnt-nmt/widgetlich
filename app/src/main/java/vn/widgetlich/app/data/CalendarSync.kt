package vn.widgetlich.app.data

import android.content.Context
import java.time.YearMonth

/**
 * Tự động ghi sự kiện của app sang lịch trên máy (Google Lịch) mỗi khi sự kiện thay đổi
 * hoặc sang tháng mới (để luôn có đủ 3 năm phía trước). Bỏ qua nếu không có gì thay đổi.
 */
object CalendarSync {
    private const val KEY_SIGNATURE = "calendar_sync_signature"

    private fun signature(calendarId: Long, events: List<UserEvent>): String =
        "$calendarId|${YearMonth.now()}|${EventRepository.eventsToJson(events).toString().hashCode()}"

    /** Trả về số sự kiện đã ghi, hoặc null nếu không cần đồng bộ / không thể đồng bộ. */
    suspend fun syncIfNeeded(context: Context, force: Boolean = false): Int? {
        val app = context.applicationContext
        val settings = SettingsRepository.get(app).settings.value
        val calendarId = settings.syncCalendarId
        if (calendarId <= 0) return null
        val device = DeviceCalendarRepository.get(app)
        if (!device.canRead() || !device.canWrite()) return null
        val events = EventRepository.get(app).events.value
        val prefs = app.getSharedPreferences(EventRepository.PREFS, Context.MODE_PRIVATE)
        val sig = signature(calendarId, events)
        if (!force && prefs.getString(KEY_SIGNATURE, null) == sig) return null
        val count = device.exportToCalendar(calendarId, events)
        prefs.edit().putString(KEY_SIGNATURE, sig).apply()
        return count
    }

    /** Ngừng tự động đồng bộ và xoá các sự kiện app đã ghi vào lịch đó. */
    suspend fun disable(context: Context, removeExported: Boolean) {
        val app = context.applicationContext
        val repo = SettingsRepository.get(app)
        val calendarId = repo.settings.value.syncCalendarId
        repo.update { it.copy(syncCalendarId = -1L) }
        app.getSharedPreferences(EventRepository.PREFS, Context.MODE_PRIVATE).edit().remove(KEY_SIGNATURE).apply()
        if (removeExported && calendarId > 0) {
            DeviceCalendarRepository.get(app).exportToCalendar(calendarId, emptyList())
        }
    }
}
