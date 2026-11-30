package vn.widgetlich.lunar

enum class Repeat(val label: String) { YEARLY("Hằng năm"), MONTHLY("Hằng tháng"), ONCE("Một lần") }

/**
 * Quy tắc lặp của một sự kiện, theo âm lịch hoặc dương lịch.
 * - YEARLY: ngày [day] tháng [month] mỗi năm.
 * - MONTHLY: ngày [day] mỗi tháng (âm lịch thì gồm cả tháng nhuận).
 * - ONCE: đúng ngày [day]/[month]/[year] (âm lịch thì xét [isLeap]).
 * Ngày 30 âm (hoặc 29-31 dương) rơi vào tháng thiếu sẽ lùi về ngày cuối tháng.
 */
data class RecurrenceRule(
    val day: Int,
    val month: Int,
    val isLunar: Boolean,
    val repeat: Repeat = Repeat.YEARLY,
    val year: Int = 0,
    val isLeap: Boolean = false,
) {
    fun occursOn(info: DayInfo): Boolean {
        return if (isLunar) {
            val l = info.lunar
            val dayMatch = l.day == day || (day > l.day && isLastLunarDay(info))
            when (repeat) {
                Repeat.YEARLY -> !l.isLeap && l.month == month && dayMatch
                Repeat.MONTHLY -> dayMatch
                Repeat.ONCE -> l.year == year && l.month == month && l.isLeap == isLeap && dayMatch
            }
        } else {
            val s = info.solar
            val length = solarMonthLength(s.month, s.year)
            val dayMatch = s.day == day || (day > length && s.day == length)
            when (repeat) {
                Repeat.YEARLY -> s.month == month && dayMatch
                Repeat.MONTHLY -> dayMatch
                Repeat.ONCE -> s.year == year && s.month == month && dayMatch
            }
        }
    }

    /** JD của lần diễn ra gần nhất kể từ [fromJd] (tính cả ngày đó), hoặc null nếu đã qua. */
    fun nextOccurrence(fromJd: Int): Int? {
        val from = DayInfo.ofJd(fromJd)
        return if (isLunar) nextLunar(from) else nextSolar(from)
    }

    private fun nextSolar(from: DayInfo): Int? {
        fun jdOf(d: Int, m: Int, y: Int) = LunarCalendar.jdFromDate(d.coerceAtMost(solarMonthLength(m, y)), m, y)
        return when (repeat) {
            Repeat.ONCE -> jdOf(day, month, year).takeIf { it >= from.jd }
            Repeat.YEARLY -> (from.solar.year..from.solar.year + 1).map { jdOf(day, month, it) }.first { it >= from.jd }
            Repeat.MONTHLY -> {
                var m = from.solar.month
                var y = from.solar.year
                for (i in 0 until 3) {
                    val jd = jdOf(day, m, y)
                    if (jd >= from.jd) return jd
                    m++
                    if (m > 12) {
                        m = 1
                        y++
                    }
                }
                null
            }
        }
    }

    private fun lunarJd(d: Int, m: Int, y: Int, leap: Boolean): Int? {
        val exact = LunarCalendar.lunarToSolar(d, m, y, leap)
            ?: if (d >= 30) LunarCalendar.lunarToSolar(29, m, y, leap) else null
        return exact?.let { LunarCalendar.jdFromDate(it.day, it.month, it.year) }
    }

    private fun nextLunar(from: DayInfo): Int? {
        val l = from.lunar
        return when (repeat) {
            Repeat.ONCE -> lunarJd(day, month, year, isLeap)?.takeIf { it >= from.jd }
            Repeat.YEARLY -> (l.year - 1..l.year + 2).firstNotNullOfOrNull { y ->
                lunarJd(day, month, y, false)?.takeIf { it >= from.jd }
            }
            Repeat.MONTHLY -> {
                var y = l.year
                var m = l.month
                var leap = l.isLeap
                for (i in 0 until 4) {
                    lunarJd(day, m, y, leap)?.let { if (it >= from.jd) return it }
                    // Sang tháng âm kế tiếp (có xét tháng nhuận).
                    if (!leap && LunarCalendar.leapMonthOfYear(y) == m) {
                        leap = true
                    } else {
                        leap = false
                        m++
                        if (m > 12) {
                            m = 1
                            y++
                        }
                    }
                }
                null
            }
        }
    }

    val description: String
        get() {
            val cal = if (isLunar) "âm lịch" else "dương lịch"
            return when (repeat) {
                Repeat.YEARLY -> "$day/$month $cal hằng năm"
                Repeat.MONTHLY -> "Ngày $day hằng tháng ($cal)"
                Repeat.ONCE -> "$day/$month${if (isLeap) " nhuận" else ""}/$year $cal"
            }
        }

    companion object {
        fun solarMonthLength(month: Int, year: Int): Int = when (month) {
            2 -> if ((year % 4 == 0 && year % 100 != 0) || year % 400 == 0) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }

        private fun isLastLunarDay(info: DayInfo): Boolean =
            DayInfo.ofJd(info.jd + 1).lunar.day == 1
    }
}
