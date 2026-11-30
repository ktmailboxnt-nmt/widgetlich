package vn.widgetlich.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Lưu sự kiện, ghi chú theo ngày và một số tuỳ chọn trong SharedPreferences. */
class EventRepository private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _events = MutableStateFlow(loadEvents())
    val events: StateFlow<List<UserEvent>> = _events.asStateFlow()

    private val _notes = MutableStateFlow(loadNotes())
    /** Ghi chú theo ngày: epochDay -> nội dung. */
    val notes: StateFlow<Map<Long, String>> = _notes.asStateFlow()

    private val _lunarReminder = MutableStateFlow(prefs.getBoolean(KEY_LUNAR_REMINDER, true))
    val lunarReminder: StateFlow<Boolean> = _lunarReminder.asStateFlow()

    fun upsert(event: UserEvent) {
        val list = _events.value
        _events.value = if (list.any { it.id == event.id }) {
            list.map { if (it.id == event.id) event else it }
        } else {
            list + event
        }
        saveEvents()
    }

    fun add(event: UserEvent) = upsert(event)

    fun remove(id: Long) {
        _events.value = _events.value.filterNot { it.id == id }
        saveEvents()
    }

    /** Thêm các sự kiện chưa có (bỏ qua trùng). Trả về số sự kiện đã thêm. */
    fun importEvents(incoming: List<UserEvent>): Int {
        val existing = _events.value.map { it.identity }.toMutableSet()
        var nextId = System.currentTimeMillis()
        val added = mutableListOf<UserEvent>()
        for (e in incoming) {
            if (existing.add(e.identity)) added += e.copy(id = nextId++)
        }
        if (added.isNotEmpty()) {
            _events.value = _events.value + added
            saveEvents()
        }
        return added.size
    }

    fun setNote(epochDay: Long, text: String) {
        val map = _notes.value.toMutableMap()
        if (text.isBlank()) map.remove(epochDay) else map[epochDay] = text.trim()
        _notes.value = map
        saveNotes()
    }

    fun importNotes(incoming: Map<Long, String>) {
        val map = _notes.value.toMutableMap()
        incoming.forEach { (k, v) -> if (k !in map) map[k] = v }
        _notes.value = map
        saveNotes()
    }

    fun setLunarReminder(enabled: Boolean) {
        _lunarReminder.value = enabled
        prefs.edit().putBoolean(KEY_LUNAR_REMINDER, enabled).apply()
    }

    private fun loadEvents(): List<UserEvent> = runCatching {
        val arr = JSONArray(prefs.getString(KEY_EVENTS, "[]"))
        (0 until arr.length()).map { UserEvent.fromJson(arr.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    private fun saveEvents() {
        prefs.edit().putString(KEY_EVENTS, eventsToJson(_events.value).toString()).apply()
    }

    private fun loadNotes(): Map<Long, String> = runCatching {
        notesFromJson(JSONObject(prefs.getString(KEY_NOTES, "{}")!!))
    }.getOrDefault(emptyMap())

    private fun saveNotes() {
        prefs.edit().putString(KEY_NOTES, notesToJson(_notes.value).toString()).apply()
    }

    companion object {
        const val PREFS = "widgetlich"
        private const val KEY_EVENTS = "events"
        private const val KEY_NOTES = "notes"
        private const val KEY_LUNAR_REMINDER = "lunar_reminder"

        fun eventsToJson(events: List<UserEvent>): JSONArray =
            JSONArray().also { arr -> events.forEach { arr.put(it.toJson()) } }

        fun eventsFromJson(arr: JSONArray): List<UserEvent> =
            (0 until arr.length()).mapNotNull { runCatching { UserEvent.fromJson(arr.getJSONObject(it)) }.getOrNull() }

        fun notesToJson(notes: Map<Long, String>): JSONObject =
            JSONObject().also { o -> notes.forEach { (k, v) -> o.put(k.toString(), v) } }

        fun notesFromJson(o: JSONObject): Map<Long, String> =
            o.keys().asSequence().mapNotNull { k -> k.toLongOrNull()?.let { it to o.getString(k) } }.toMap()

        @Volatile
        private var instance: EventRepository? = null

        fun get(context: Context): EventRepository =
            instance ?: synchronized(this) {
                instance ?: EventRepository(context).also { instance = it }
            }
    }
}
