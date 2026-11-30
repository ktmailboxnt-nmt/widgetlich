package vn.widgetlich.app.data

import android.content.Context
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class City(val id: String, val name: String, val lat: Double, val lon: Double)

val CITIES = listOf(
    City("hanoi", "Hà Nội", 21.03, 105.85),
    City("hcm", "TP. Hồ Chí Minh", 10.82, 106.63),
    City("danang", "Đà Nẵng", 16.05, 108.22),
    City("haiphong", "Hải Phòng", 20.86, 106.68),
    City("cantho", "Cần Thơ", 10.03, 105.78),
    City("hue", "Huế", 16.46, 107.59),
    City("nhatrang", "Nha Trang", 12.24, 109.19),
    City("dalat", "Đà Lạt", 11.94, 108.44),
    City("vungtau", "Vũng Tàu", 10.35, 107.08),
    City("quynhon", "Quy Nhơn", 13.78, 109.22),
    City("vinh", "Vinh", 18.68, 105.68),
    City("halong", "Hạ Long", 20.95, 107.08),
    City("bmt", "Buôn Ma Thuột", 12.67, 108.04),
    City("bienhoa", "Biên Hòa", 10.95, 106.82),
    City("thainguyen", "Thái Nguyên", 21.59, 105.85),
    City("namdinh", "Nam Định", 20.43, 106.17),
    City("thanhhoa", "Thanh Hóa", 19.81, 105.78),
    City("sapa", "Sa Pa", 22.34, 103.84),
    City("phuquoc", "Phú Quốc", 10.22, 103.96),
    City("pleiku", "Pleiku", 13.98, 108.00),
    City("camau", "Cà Mau", 9.18, 105.15),
    City("longxuyen", "Long Xuyên", 10.38, 105.44),
    City("mytho", "Mỹ Tho", 10.36, 106.36),
    City("bacninh", "Bắc Ninh", 21.19, 106.08),
    City("haiduong", "Hải Dương", 20.94, 106.33),
    City("quangngai", "Quảng Ngãi", 15.12, 108.80),
    City("phanthiet", "Phan Thiết", 10.93, 108.10),
    City("dienbien", "Điện Biên Phủ", 21.39, 103.02),
    City("hagiang", "Hà Giang", 22.82, 104.98),
    City("caobang", "Cao Bằng", 22.67, 106.26),
)

data class DailyWeather(val date: LocalDate, val code: Int, val min: Double, val max: Double, val rainChance: Int)

data class WeatherData(
    val place: String,
    val currentTemp: Double,
    val currentCode: Int,
    val days: List<DailyWeather>,
    val fetchedAt: Long,
) {
    fun forDate(date: LocalDate): DailyWeather? = days.firstOrNull { it.date == date }
}

/** Mã thời tiết WMO -> biểu tượng và mô tả tiếng Việt. */
fun weatherIcon(code: Int): String = when (code) {
    0 -> "☀️"
    1, 2 -> "🌤️"
    3 -> "☁️"
    45, 48 -> "🌫️"
    in 51..57 -> "🌦️"
    in 61..67, in 80..82 -> "🌧️"
    in 71..77, 85, 86 -> "❄️"
    in 95..99 -> "⛈️"
    else -> "🌡️"
}

fun weatherLabel(code: Int): String = when (code) {
    0 -> "Trời quang"
    1, 2 -> "Ít mây"
    3 -> "Nhiều mây"
    45, 48 -> "Sương mù"
    in 51..57 -> "Mưa phùn"
    in 61..65 -> "Mưa"
    66, 67 -> "Mưa lạnh"
    in 71..77, 85, 86 -> "Tuyết"
    in 80..82 -> "Mưa rào"
    in 95..99 -> "Dông"
    else -> "—"
}

/** Thời tiết từ Open-Meteo (miễn phí, không cần khoá API), lưu tạm để widget dùng offline. */
class WeatherRepository private constructor(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences(EventRepository.PREFS, Context.MODE_PRIVATE)

    private val _weather = MutableStateFlow(load())
    val weather: StateFlow<WeatherData?> = _weather.asStateFlow()

    private fun location(settings: AppSettings): City? = when (settings.weatherCity) {
        "" -> null
        "gps" -> if (settings.gpsLat == 0.0 && settings.gpsLon == 0.0) null
        else City("gps", "Vị trí của bạn", settings.gpsLat, settings.gpsLon)
        else -> CITIES.firstOrNull { it.id == settings.weatherCity }
    }

    /** Tải lại nếu dữ liệu cũ hơn [maxAgeMs] hoặc đổi địa điểm. */
    suspend fun refresh(force: Boolean = false, maxAgeMs: Long = 60 * 60 * 1000L) {
        val settings = SettingsRepository.get(app).settings.value
        val city = location(settings)
        if (city == null) {
            _weather.value = null
            return
        }
        val cached = _weather.value
        if (!force && cached != null && cached.place == city.name &&
            System.currentTimeMillis() - cached.fetchedAt < maxAgeMs
        ) {
            return
        }
        val data = runCatching { fetch(city) }.getOrNull() ?: return
        _weather.value = data
        prefs.edit().putString(KEY, toJson(data).toString()).apply()
    }

    private suspend fun fetch(city: City): WeatherData = withContext(Dispatchers.IO) {
        val url = URL(
            "https://api.open-meteo.com/v1/forecast?latitude=${city.lat}&longitude=${city.lon}" +
                "&current=temperature_2m,weather_code" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                "&timezone=Asia%2FBangkok&forecast_days=10",
        )
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        try {
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            parse(JSONObject(body), city.name)
        } finally {
            conn.disconnect()
        }
    }

    private fun parse(o: JSONObject, place: String): WeatherData {
        val current = o.getJSONObject("current")
        val daily = o.getJSONObject("daily")
        val dates = daily.getJSONArray("time")
        val codes = daily.getJSONArray("weather_code")
        val max = daily.getJSONArray("temperature_2m_max")
        val min = daily.getJSONArray("temperature_2m_min")
        val rain = daily.optJSONArray("precipitation_probability_max")
        val days = (0 until dates.length()).map { i ->
            DailyWeather(
                date = LocalDate.parse(dates.getString(i)),
                code = codes.optInt(i, -1),
                min = min.optDouble(i, 0.0),
                max = max.optDouble(i, 0.0),
                rainChance = rain?.optInt(i, 0) ?: 0,
            )
        }
        return WeatherData(
            place = place,
            currentTemp = current.optDouble("temperature_2m", 0.0),
            currentCode = current.optInt("weather_code", -1),
            days = days,
            fetchedAt = System.currentTimeMillis(),
        )
    }

    private fun toJson(d: WeatherData): JSONObject {
        val days = org.json.JSONArray()
        d.days.forEach {
            days.put(
                JSONObject().put("date", it.date.toString()).put("code", it.code)
                    .put("min", it.min).put("max", it.max).put("rain", it.rainChance),
            )
        }
        return JSONObject().put("place", d.place).put("temp", d.currentTemp).put("code", d.currentCode)
            .put("at", d.fetchedAt).put("days", days)
    }

    private fun load(): WeatherData? = runCatching {
        val o = JSONObject(prefs.getString(KEY, null)!!)
        val arr = o.getJSONArray("days")
        WeatherData(
            place = o.getString("place"),
            currentTemp = o.getDouble("temp"),
            currentCode = o.getInt("code"),
            fetchedAt = o.getLong("at"),
            days = (0 until arr.length()).map {
                val d = arr.getJSONObject(it)
                DailyWeather(LocalDate.parse(d.getString("date")), d.getInt("code"), d.getDouble("min"), d.getDouble("max"), d.optInt("rain"))
            },
        )
    }.getOrNull()

    fun clear() {
        _weather.value = null
        prefs.edit().remove(KEY).apply()
    }

    companion object {
        private const val KEY = "weather_cache"

        @Volatile
        private var instance: WeatherRepository? = null

        fun get(context: Context): WeatherRepository =
            instance ?: synchronized(this) {
                instance ?: WeatherRepository(context).also { instance = it }
            }
    }
}
