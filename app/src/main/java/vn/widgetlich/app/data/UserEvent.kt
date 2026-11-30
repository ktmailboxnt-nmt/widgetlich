package vn.widgetlich.app.data

import java.time.LocalDate
import org.json.JSONObject
import vn.widgetlich.lunar.DayInfo
import vn.widgetlich.lunar.RecurrenceRule
import vn.widgetlich.lunar.Repeat

enum class EventType(val label: String, val emoji: String) {
    GIO("Ngày giỗ", "🕯️"),
    BIRTHDAY("Sinh nhật", "🎂"),
    ANNIVERSARY("Kỷ niệm", "💝"),
    WORSHIP("Cúng lễ", "🪔"),
    WORK("Công việc", "💼"),
    OTHER("Khác", "📌"),
}

/** Sự kiện của người dùng với quy tắc lặp âm / dương lịch. */
data class UserEvent(
    val id: Long,
    val title: String,
    val rule: RecurrenceRule,
    val type: EventType,
    /** Nhắc trước bao nhiêu ngày (0 = chỉ nhắc đúng ngày). */
    val remindDaysBefore: Int = 0,
    val remindHour: Int = 7,
    val remindMinute: Int = 0,
    val note: String = "",
    /** Quan hệ với người đã mất (ngày giỗ), ví dụ "Ông nội". */
    val relation: String = "",
    /** Năm mất (âm lịch), để tính giỗ lần thứ mấy. */
    val deathYear: Int? = null,
) {
    val dateLabel: String get() = rule.description

    val timeLabel: String get() = "%02d:%02d".format(remindHour, remindMinute)

    fun matches(info: DayInfo): Boolean = rule.occursOn(info)

    /** Ngày gần nhất (tính cả hôm nay) mà sự kiện diễn ra, hoặc null nếu đã qua (sự kiện một lần). */
    fun nextOccurrence(from: LocalDate): LocalDate? {
        val jd = rule.nextOccurrence((from.toEpochDay() + EPOCH_JD).toInt()) ?: return null
        return LocalDate.ofEpochDay(jd - EPOCH_JD)
    }

    /** Giỗ lần thứ mấy vào ngày [date] (null nếu không có năm mất). */
    fun anniversaryNumber(date: LocalDate): Int? =
        deathYear?.let { date.toDayInfo().lunar.year - it }?.takeIf { it > 0 }

    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("title", title)
        .put("day", rule.day)
        .put("month", rule.month)
        .put("year", rule.year)
        .put("lunar", rule.isLunar)
        .put("leap", rule.isLeap)
        .put("repeat", rule.repeat.name)
        .put("type", type.name)
        .put("remind", remindDaysBefore)
        .put("hour", remindHour)
        .put("minute", remindMinute)
        .put("note", note)
        .put("relation", relation)
        .put("deathYear", deathYear ?: 0)

    /** Khoá để nhận biết trùng lặp khi nhập dữ liệu. */
    val identity: String get() = "${title.trim().lowercase()}|${rule.day}|${rule.month}|${rule.isLunar}|${rule.repeat}"

    companion object {
        const val EPOCH_JD = 2440588L

        fun fromJson(o: JSONObject) = UserEvent(
            id = o.getLong("id"),
            title = o.getString("title"),
            rule = RecurrenceRule(
                day = o.getInt("day"),
                month = o.getInt("month"),
                isLunar = o.optBoolean("lunar", true),
                repeat = runCatching { Repeat.valueOf(o.getString("repeat")) }.getOrDefault(Repeat.YEARLY),
                year = o.optInt("year", 0),
                isLeap = o.optBoolean("leap", false),
            ),
            type = runCatching { EventType.valueOf(o.getString("type")) }.getOrDefault(EventType.OTHER),
            remindDaysBefore = o.optInt("remind", 0),
            remindHour = o.optInt("hour", 7),
            remindMinute = o.optInt("minute", 0),
            note = o.optString("note", ""),
            relation = o.optString("relation", ""),
            deathYear = o.optInt("deathYear", 0).takeIf { it > 0 },
        )
    }
}
