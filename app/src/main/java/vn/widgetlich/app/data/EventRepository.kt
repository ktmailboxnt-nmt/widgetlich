package vn.widgetlich.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

/** Lưu sự kiện của người dùng và các tuỳ chọn trong SharedPreferences. */
class EventRepository private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _events = MutableStateFlow(load())
    val events: StateFlow<List<UserEvent>> = _events.asStateFlow()

    private val _lunarReminder = MutableStateFlow(prefs.getBoolean(KEY_LUNAR_REMINDER, true))
    val lunarReminder: StateFlow<Boolean> = _lunarReminder.asStateFlow()

    fun add(event: UserEvent) {
        _events.value = _events.value + event
        save()
    }

    fun remove(id: Long) {
        _events.value = _events.value.filterNot { it.id == id }
        save()
    }

    fun setLunarReminder(enabled: Boolean) {
        _lunarReminder.value = enabled
        prefs.edit().putBoolean(KEY_LUNAR_REMINDER, enabled).apply()
    }

    private fun load(): List<UserEvent> = runCatching {
        val arr = JSONArray(prefs.getString(KEY_EVENTS, "[]"))
        (0 until arr.length()).map { UserEvent.fromJson(arr.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    private fun save() {
        val arr = JSONArray()
        _events.value.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(KEY_EVENTS, arr.toString()).apply()
    }

    companion object {
        const val PREFS = "widgetlich"
        private const val KEY_EVENTS = "events"
        private const val KEY_LUNAR_REMINDER = "lunar_reminder"

        @Volatile
        private var instance: EventRepository? = null

        fun get(context: Context): EventRepository =
            instance ?: synchronized(this) {
                instance ?: EventRepository(context).also { instance = it }
            }
    }
}
