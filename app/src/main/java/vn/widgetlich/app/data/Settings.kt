package vn.widgetlich.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import vn.widgetlich.app.ui.theme.Palette

enum class DarkMode(val label: String) { SYSTEM("Theo máy"), LIGHT("Sáng"), DARK("Tối") }

data class AppSettings(
    val palette: Palette = Palette.RED,
    val darkMode: DarkMode = DarkMode.SYSTEM,
    /** Năm sinh âm lịch, dùng để cảnh báo ngày xung tuổi. */
    val birthYear: Int? = null,
    /** Đánh dấu ngày tốt (hoàng đạo) trên lịch tháng. */
    val showGoodDays: Boolean = true,
)

class SettingsRepository private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(EventRepository.PREFS, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString(KEY_PALETTE, next.palette.name)
            .putString(KEY_DARK, next.darkMode.name)
            .putInt(KEY_BIRTH_YEAR, next.birthYear ?: 0)
            .putBoolean(KEY_GOOD_DAYS, next.showGoodDays)
            .apply()
    }

    private fun load() = AppSettings(
        palette = runCatching { Palette.valueOf(prefs.getString(KEY_PALETTE, null)!!) }.getOrDefault(Palette.RED),
        darkMode = runCatching { DarkMode.valueOf(prefs.getString(KEY_DARK, null)!!) }.getOrDefault(DarkMode.SYSTEM),
        birthYear = prefs.getInt(KEY_BIRTH_YEAR, 0).takeIf { it > 0 },
        showGoodDays = prefs.getBoolean(KEY_GOOD_DAYS, true),
    )

    companion object {
        private const val KEY_PALETTE = "palette"
        private const val KEY_DARK = "dark_mode"
        private const val KEY_BIRTH_YEAR = "birth_year"
        private const val KEY_GOOD_DAYS = "show_good_days"

        @Volatile
        private var instance: SettingsRepository? = null

        fun get(context: Context): SettingsRepository =
            instance ?: synchronized(this) {
                instance ?: SettingsRepository(context).also { instance = it }
            }
    }
}
