package vn.widgetlich.app.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject
import vn.widgetlich.lunar.Ics
import vn.widgetlich.lunar.IcsEvent
import vn.widgetlich.lunar.SolarDate

/** Sao lưu / khôi phục, chia sẻ mã sự kiện và xuất file .ics. */
object Backup {
    private const val SHARE_PREFIX = "LICHVIET1:"

    fun exportJson(repo: EventRepository): String = JSONObject()
        .put("app", "LichViet")
        .put("version", 1)
        .put("events", EventRepository.eventsToJson(repo.events.value))
        .put("notes", EventRepository.notesToJson(repo.notes.value))
        .toString(2)

    /** Trả về (số sự kiện mới, số ghi chú trong file). */
    fun importJson(repo: EventRepository, text: String): Pair<Int, Int> {
        val o = JSONObject(text)
        val events = EventRepository.eventsFromJson(o.optJSONArray("events") ?: JSONArray())
        val notes = EventRepository.notesFromJson(o.optJSONObject("notes") ?: JSONObject())
        val added = repo.importEvents(events)
        repo.importNotes(notes)
        return added to notes.size
    }

    fun writeText(context: Context, uri: Uri, text: String) {
        context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            ?: error("Không mở được file")
    }

    fun readText(context: Context, uri: Uri): String =
        context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            ?: error("Không đọc được file")

    /** Mã chia sẻ (gửi qua Zalo, Messenger...) chứa các sự kiện được chọn. */
    fun shareCode(events: List<UserEvent>): String {
        val json = EventRepository.eventsToJson(events).toString()
        val b64 = Base64.encodeToString(json.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        return SHARE_PREFIX + b64
    }

    fun parseShareCode(text: String): List<UserEvent> {
        val start = text.indexOf(SHARE_PREFIX)
        require(start >= 0) { "Không tìm thấy mã Lịch Việt" }
        val b64 = text.substring(start + SHARE_PREFIX.length).trim().takeWhile { !it.isWhitespace() }
        val json = String(Base64.decode(b64, Base64.DEFAULT), Charsets.UTF_8)
        return EventRepository.eventsFromJson(JSONArray(json))
    }

    /** File .ics chứa các lần diễn ra của sự kiện trong [years] năm tới (đã đổi sang dương lịch). */
    fun buildIcs(events: List<UserEvent>, from: LocalDate, years: Int = 3): String {
        val end = from.plusYears(years.toLong())
        val items = mutableListOf<IcsEvent>()
        for (e in events) {
            var date = e.nextOccurrence(from)
            var count = 0
            while (date != null && date.isBefore(end) && count < 200) {
                val info = date.toDayInfo()
                val n = e.anniversaryNumber(date)
                val title = buildString {
                    append(e.type.emoji).append(' ').append(e.title)
                    if (n != null) append(" (giỗ lần thứ ").append(n).append(')')
                }
                items += IcsEvent(
                    uid = "${e.id}-${date.toEpochDay()}@lichviet",
                    title = title,
                    date = SolarDate(date.dayOfMonth, date.monthValue, date.year),
                    description = "${e.dateLabel} · Âm lịch ${info.lunarShort}/${info.lunar.year}" +
                        if (e.note.isNotBlank()) "\n${e.note}" else "",
                )
                date = e.nextOccurrence(date.plusDays(1))
                count++
            }
        }
        return Ics.build(items)
    }
}
