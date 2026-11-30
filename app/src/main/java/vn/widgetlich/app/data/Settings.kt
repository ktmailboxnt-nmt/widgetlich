package vn.widgetlich.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import vn.widgetlich.app.ui.theme.Palette

enum class DarkMode(val label: String) { SYSTEM("Theo máy"), LIGHT("Sáng"), DARK("Tối") }

enum class TetMode(val label: String) { AUTO("Tự động"), ON("Luôn bật"), OFF("Tắt") }

enum class WidgetStyle(val label: String) {
    COLOR("Màu"),
    GLASS("Kính mờ"),
    TRANSPARENT("Trong suốt"),
}

data class AppSettings(
    val palette: Palette = Palette.RED,
    val darkMode: DarkMode = DarkMode.SYSTEM,
    /** Năm sinh âm lịch, dùng để cảnh báo ngày xung tuổi. */
    val birthYear: Int? = null,
    /** Đánh dấu ngày tốt (hoàng đạo) trên lịch tháng. */
    val showGoodDays: Boolean = true,
    /** Tuần bắt đầu từ Chủ nhật thay vì Thứ Hai. */
    val sundayFirst: Boolean = false,
    val widgetStyle: WidgetStyle = WidgetStyle.COLOR,
    /** Hiệu ứng động (hoa rơi, lá rơi...). */
    val animations: Boolean = true,
    /** Mã thành phố xem thời tiết ("" = tắt, "gps" = vị trí hiện tại). */
    val weatherCity: String = "",
    val gpsLat: Double = 0.0,
    val gpsLon: Double = 0.0,
    /** Thẻ hôm nay dùng nền bầu trời đổi theo giờ. */
    val skyHero: Boolean = true,
    /** Chủ đề Tết: câu đối, lì xì rơi, nhạc xuân. */
    val tetMode: TetMode = TetMode.AUTO,
    /** Hiện sự kiện từ lịch trên máy (Google Lịch...). */
    val deviceCalendar: Boolean = false,
    /** Các lịch trên máy bị ẩn. */
    val hiddenCalendars: Set<Long> = emptySet(),
    /** Lịch trên máy được tự động ghi sự kiện của app (-1 = tắt). */
    val syncCalendarId: Long = -1L,
    /** Hiện ngày âm thường trực trên thanh trạng thái. */
    val statusBarLunar: Boolean = false,
    /** Hình nền động: hiện chữ ngày tháng. */
    val wallpaperShowDate: Boolean = true,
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
            .putBoolean(KEY_SUNDAY_FIRST, next.sundayFirst)
            .putString(KEY_WIDGET_STYLE, next.widgetStyle.name)
            .putBoolean(KEY_ANIMATIONS, next.animations)
            .putString(KEY_WEATHER_CITY, next.weatherCity)
            .putString(KEY_GPS, "${next.gpsLat},${next.gpsLon}")
            .putBoolean(KEY_SKY, next.skyHero)
            .putString(KEY_TET, next.tetMode.name)
            .putBoolean(KEY_DEVICE_CAL, next.deviceCalendar)
            .putString(KEY_HIDDEN_CALS, next.hiddenCalendars.joinToString(","))
            .putLong(KEY_SYNC_CAL, next.syncCalendarId)
            .putBoolean(KEY_STATUS_BAR, next.statusBarLunar)
            .putBoolean(KEY_WALLPAPER_DATE, next.wallpaperShowDate)
            .apply()
    }

    private fun load(): AppSettings {
        val gps = prefs.getString(KEY_GPS, "0,0")!!.split(",")
        return AppSettings(
            palette = runCatching { Palette.valueOf(prefs.getString(KEY_PALETTE, null)!!) }.getOrDefault(Palette.RED),
            darkMode = runCatching { DarkMode.valueOf(prefs.getString(KEY_DARK, null)!!) }.getOrDefault(DarkMode.SYSTEM),
            birthYear = prefs.getInt(KEY_BIRTH_YEAR, 0).takeIf { it > 0 },
            showGoodDays = prefs.getBoolean(KEY_GOOD_DAYS, true),
            sundayFirst = prefs.getBoolean(KEY_SUNDAY_FIRST, false),
            widgetStyle = runCatching { WidgetStyle.valueOf(prefs.getString(KEY_WIDGET_STYLE, null)!!) }
                .getOrDefault(WidgetStyle.COLOR),
            animations = prefs.getBoolean(KEY_ANIMATIONS, true),
            weatherCity = prefs.getString(KEY_WEATHER_CITY, "") ?: "",
            gpsLat = gps.getOrNull(0)?.toDoubleOrNull() ?: 0.0,
            gpsLon = gps.getOrNull(1)?.toDoubleOrNull() ?: 0.0,
            skyHero = prefs.getBoolean(KEY_SKY, true),
            tetMode = runCatching { TetMode.valueOf(prefs.getString(KEY_TET, null)!!) }.getOrDefault(TetMode.AUTO),
            deviceCalendar = prefs.getBoolean(KEY_DEVICE_CAL, false),
            hiddenCalendars = prefs.getString(KEY_HIDDEN_CALS, "")!!.split(",").mapNotNull { it.toLongOrNull() }.toSet(),
            syncCalendarId = prefs.getLong(KEY_SYNC_CAL, -1L),
            statusBarLunar = prefs.getBoolean(KEY_STATUS_BAR, false),
            wallpaperShowDate = prefs.getBoolean(KEY_WALLPAPER_DATE, true),
        )
    }

    companion object {
        private const val KEY_PALETTE = "palette"
        private const val KEY_DARK = "dark_mode"
        private const val KEY_BIRTH_YEAR = "birth_year"
        private const val KEY_GOOD_DAYS = "show_good_days"
        private const val KEY_SUNDAY_FIRST = "sunday_first"
        private const val KEY_WIDGET_STYLE = "widget_style"
        private const val KEY_ANIMATIONS = "animations"
        private const val KEY_WEATHER_CITY = "weather_city"
        private const val KEY_GPS = "gps"
        private const val KEY_SKY = "sky_hero"
        private const val KEY_TET = "tet_mode"
        private const val KEY_DEVICE_CAL = "device_calendar"
        private const val KEY_HIDDEN_CALS = "hidden_calendars"
        private const val KEY_SYNC_CAL = "sync_calendar_id"
        private const val KEY_STATUS_BAR = "status_bar_lunar"
        private const val KEY_WALLPAPER_DATE = "wallpaper_show_date"

        @Volatile
        private var instance: SettingsRepository? = null

        fun get(context: Context): SettingsRepository =
            instance ?: synchronized(this) {
                instance ?: SettingsRepository(context).also { instance = it }
            }
    }
}
