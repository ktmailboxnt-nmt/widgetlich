package vn.widgetlich.app.data

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/** Một lịch trên máy (Google Lịch, Samsung Calendar...). */
data class DeviceCalendarInfo(
    val id: Long,
    val name: String,
    val account: String,
    val color: Int,
    val writable: Boolean,
)

/** Một lần diễn ra của sự kiện từ lịch trên máy. */
data class DeviceEvent(
    val eventId: Long,
    val title: String,
    val begin: Long,
    val end: Long,
    val allDay: Boolean,
    val color: Int,
    val location: String,
    val calendarName: String,
) {
    fun timeLabel(): String {
        if (allDay) return "Cả ngày"
        val zone = ZoneId.systemDefault()
        val b = Instant.ofEpochMilli(begin).atZone(zone).toLocalTime()
        val e = Instant.ofEpochMilli(end).atZone(zone).toLocalTime()
        return "%02d:%02d – %02d:%02d".format(b.hour, b.minute, e.hour, e.minute)
    }
}

/**
 * Đọc / ghi lịch trên máy qua CalendarContract. Google Lịch đồng bộ sự kiện của tài khoản
 * Google vào đây, nên app đọc được sự kiện Google Lịch mà không cần đăng nhập riêng,
 * và sự kiện app ghi vào sẽ tự đồng bộ lên Google Lịch.
 */
class DeviceCalendarRepository private constructor(context: Context) {
    private val app = context.applicationContext

    private val _events = MutableStateFlow<Map<LocalDate, List<DeviceEvent>>>(emptyMap())
    val events: StateFlow<Map<LocalDate, List<DeviceEvent>>> = _events.asStateFlow()

    private val _calendars = MutableStateFlow<List<DeviceCalendarInfo>>(emptyList())
    val calendars: StateFlow<List<DeviceCalendarInfo>> = _calendars.asStateFlow()

    fun canRead() = ContextCompat.checkSelfPermission(app, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
    fun canWrite() = ContextCompat.checkSelfPermission(app, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /** Tải lại danh sách lịch và sự kiện (khoảng 3 tháng trước đến 15 tháng sau). */
    suspend fun refresh() = withContext(Dispatchers.IO) {
        val settings = SettingsRepository.get(app).settings.value
        if (!settings.deviceCalendar || !canRead()) {
            _events.value = emptyMap()
            _calendars.value = if (canRead()) runCatching { loadCalendars() }.getOrDefault(emptyList()) else emptyList()
            return@withContext
        }
        val cals = runCatching { loadCalendars() }.getOrDefault(emptyList())
        _calendars.value = cals
        val today = LocalDate.now()
        val visible = cals.filter { it.id !in settings.hiddenCalendars }
        _events.value = runCatching {
            loadEvents(today.minusMonths(3), today.plusMonths(15), visible)
        }.getOrDefault(emptyMap())
    }

    private fun loadCalendars(): List<DeviceCalendarInfo> {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
        )
        val result = mutableListOf<DeviceCalendarInfo>()
        app.contentResolver.query(CalendarContract.Calendars.CONTENT_URI, projection, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                result += DeviceCalendarInfo(
                    id = c.getLong(0),
                    name = c.getString(1) ?: "Lịch",
                    account = c.getString(2) ?: "",
                    color = c.getInt(3),
                    writable = c.getInt(4) >= CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR,
                )
            }
        }
        return result.sortedBy { it.account + it.name }
    }

    private fun loadEvents(from: LocalDate, to: LocalDate, calendars: List<DeviceCalendarInfo>): Map<LocalDate, List<DeviceEvent>> {
        if (calendars.isEmpty()) return emptyMap()
        val zone = ZoneId.systemDefault()
        val start = from.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = to.atStartOfDay(zone).toInstant().toEpochMilli()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, start)
            ContentUris.appendId(it, end)
        }.build()
        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.CALENDAR_ID,
            CalendarContract.Instances.DISPLAY_COLOR,
            CalendarContract.Instances.EVENT_LOCATION,
        )
        val ids = calendars.associateBy { it.id }
        val map = mutableMapOf<LocalDate, MutableList<DeviceEvent>>()
        app.contentResolver.query(uri, projection, null, null, "${CalendarContract.Instances.BEGIN} ASC")?.use { c ->
            while (c.moveToNext()) {
                val cal = ids[c.getLong(5)] ?: continue
                val allDay = c.getInt(4) == 1
                val ev = DeviceEvent(
                    eventId = c.getLong(0),
                    title = c.getString(1)?.takeIf { it.isNotBlank() } ?: "(Không có tiêu đề)",
                    begin = c.getLong(2),
                    end = c.getLong(3),
                    allDay = allDay,
                    color = c.getInt(6),
                    location = c.getString(7) ?: "",
                    calendarName = cal.name,
                )
                // Sự kiện cả ngày lưu theo giờ UTC; sự kiện thường theo giờ máy.
                val evZone = if (allDay) ZoneOffset.UTC else zone
                val first = Instant.ofEpochMilli(ev.begin).atZone(evZone).toLocalDate()
                val lastInstant = if (ev.end > ev.begin) ev.end - 1 else ev.begin
                val last = Instant.ofEpochMilli(lastInstant).atZone(evZone).toLocalDate()
                var d = first
                var guard = 0
                while (!d.isAfter(last) && guard < 62) {
                    map.getOrPut(d) { mutableListOf() } += ev
                    d = d.plusDays(1)
                    guard++
                }
            }
        }
        return map
    }

    /**
     * Ghi các lần diễn ra của sự kiện app (ngày giỗ, sinh nhật âm lịch...) vào lịch [calendarId]
     * trong [years] năm tới. Xoá các bản ghi cũ do app tạo trước đó để không bị trùng.
     * Trả về số sự kiện đã ghi.
     */
    suspend fun exportToCalendar(calendarId: Long, events: List<UserEvent>, years: Int = 3): Int = withContext(Dispatchers.IO) {
        val resolver = app.contentResolver
        resolver.delete(
            CalendarContract.Events.CONTENT_URI,
            "${CalendarContract.Events.CALENDAR_ID} = ? AND ${CalendarContract.Events.DESCRIPTION} LIKE ?",
            arrayOf(calendarId.toString(), "%$TAG%"),
        )
        val today = LocalDate.now()
        val end = today.plusYears(years.toLong())
        var count = 0
        for (e in events) {
            var date = e.nextOccurrence(today)
            var guard = 0
            while (date != null && date.isBefore(end) && guard < 200) {
                val info = date.toDayInfo()
                val nth = e.anniversaryNumber(date)?.let { " (giỗ lần thứ $it)" } ?: ""
                val startMs = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                val values = ContentValues().apply {
                    put(CalendarContract.Events.CALENDAR_ID, calendarId)
                    put(CalendarContract.Events.TITLE, "${e.type.emoji} ${e.title}$nth")
                    put(
                        CalendarContract.Events.DESCRIPTION,
                        "${e.dateLabel} · Âm lịch ${info.lunarShort}/${info.lunar.year}" +
                            (if (e.note.isNotBlank()) "\n${e.note}" else "") + "\n$TAG",
                    )
                    put(CalendarContract.Events.DTSTART, startMs)
                    put(CalendarContract.Events.DTEND, startMs + 24L * 60 * 60 * 1000)
                    put(CalendarContract.Events.ALL_DAY, 1)
                    put(CalendarContract.Events.EVENT_TIMEZONE, "UTC")
                }
                if (resolver.insert(CalendarContract.Events.CONTENT_URI, values) != null) count++
                date = e.nextOccurrence(date.plusDays(1))
                guard++
            }
        }
        count
    }

    companion object {
        /** Đánh dấu sự kiện do Lịch Việt tạo trong lịch máy. */
        const val TAG = "[LichViet]"

        @Volatile
        private var instance: DeviceCalendarRepository? = null

        fun get(context: Context): DeviceCalendarRepository =
            instance ?: synchronized(this) {
                instance ?: DeviceCalendarRepository(context).also { instance = it }
            }
    }
}
