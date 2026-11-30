package vn.widgetlich.lunar

enum class MoonPhase(val label: String, val emoji: String) {
    NEW("Trăng non", "🌑"),
    WAXING_CRESCENT("Trăng lưỡi liềm đầu tháng", "🌒"),
    FIRST_QUARTER("Bán nguyệt đầu tháng", "🌓"),
    WAXING_GIBBOUS("Trăng khuyết đầu tháng", "🌔"),
    FULL("Trăng tròn", "🌕"),
    WANING_GIBBOUS("Trăng khuyết cuối tháng", "🌖"),
    LAST_QUARTER("Bán nguyệt cuối tháng", "🌗"),
    WANING_CRESCENT("Trăng lưỡi liềm cuối tháng", "🌘");

    companion object {
        private const val SYNODIC = 29.530588853

        fun ofJd(jd: Int): MoonPhase {
            val fraction = LunarCalendar.moonAge(jd) / SYNODIC
            val index = ((fraction * 8) + 0.5).toInt() % 8
            return entries[index]
        }
    }
}
