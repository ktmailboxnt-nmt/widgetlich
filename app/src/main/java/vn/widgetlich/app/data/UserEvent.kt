package vn.widgetlich.app.data

import java.time.LocalDate
import java.time.YearMonth
import org.json.JSONObject
import vn.widgetlich.lunar.DayInfo
import vn.widgetlich.lunar.LunarCalendar

enum class EventType(val label: String, val emoji: String) {
    GIO("Ngày giỗ", "🕯️"),
    BIRTHDAY("Sinh nhật", "🎂"),
    ANNIVERSARY("Kỷ niệm", "💝"),
    OTHER("Khác", "📌"),
}

/** Sự kiện lặp lại hằng năm theo lịch âm hoặc dương. */
data class UserEvent(
    val id: Long,
    val title: String,
    val day: Int,
    val month: Int,
    val isLunar: Boolean,
    val type: EventType,
    /** Nhắc trước bao nhiêu ngày (0 = chỉ nhắc đúng ngày). */
    val remindDaysBefore: Int,
) {
    val dateLabel: String
        get() = "$day/$month ${if (isLunar) "âm lịch" else "dương lịch"}"

    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("title", title)
        .put("day", day)
        .put("month", month)
        .put("lunar", isLunar)
        .put("type", type.name)
        .put("remind", remindDaysBefore)

    /** Sự kiện có rơi vào ngày này không. */
    fun matches(info: DayInfo): Boolean = if (isLunar) {
        !info.lunar.isLeap && info.lunar.month == month && (
            info.lunar.day == day ||
                (day == 30 && info.lunar.day == 29 &&
                    LunarCalendar.lunarMonthLength(month, info.lunar.year) == 29)
            )
    } else {
        val length = YearMonth.of(info.solar.year, info.solar.month).lengthOfMonth()
        info.solar.month == month && (info.solar.day == day || (day > length && info.solar.day == length))
    }

    /** Ngày dương lịch gần nhất (tính cả hôm nay) mà sự kiện diễn ra. */
    fun nextOccurrence(from: LocalDate): LocalDate {
        if (isLunar) {
            val lunarYear = from.toDayInfo().lunar.year
            for (y in lunarYear - 1..lunarYear + 2) {
                val solar = LunarCalendar.lunarToSolar(day, month, y)
                    ?: if (day == 30) LunarCalendar.lunarToSolar(29, month, y) else null
                val date = solar?.toLocalDate() ?: continue
                if (!date.isBefore(from)) return date
            }
        } else {
            for (y in from.year..from.year + 1) {
                val date = YearMonth.of(y, month).clampDay(day)
                if (!date.isBefore(from)) return date
            }
        }
        return from
    }

    companion object {
        fun fromJson(o: JSONObject) = UserEvent(
            id = o.getLong("id"),
            title = o.getString("title"),
            day = o.getInt("day"),
            month = o.getInt("month"),
            isLunar = o.getBoolean("lunar"),
            type = runCatching { EventType.valueOf(o.getString("type")) }.getOrDefault(EventType.OTHER),
            remindDaysBefore = o.optInt("remind", 0),
        )
    }
}
