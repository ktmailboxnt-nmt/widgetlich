package vn.widgetlich.app.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import vn.widgetlich.lunar.DayInfo
import vn.widgetlich.lunar.Holiday
import vn.widgetlich.lunar.LunarCalendar
import vn.widgetlich.lunar.SolarDate

fun LocalDate.toDayInfo(): DayInfo = DayInfo.of(dayOfMonth, monthValue, year)

fun SolarDate.toLocalDate(): LocalDate = LocalDate.of(year, month, day)

fun LocalDate.weekdayName(): String = DayInfo.WEEKDAYS[dayOfWeek.value - 1]

fun LocalDate.shortText(): String = "%d/%d/%d".format(dayOfMonth, monthValue, year)

fun daysBetween(from: LocalDate, to: LocalDate): Long = ChronoUnit.DAYS.between(from, to)

/** Mô tả khoảng cách ngày, ví dụ "Hôm nay", "Ngày mai", "Còn 12 ngày", "3 ngày trước". */
fun relativeText(today: LocalDate, date: LocalDate): String {
    val d = daysBetween(today, date)
    return when {
        d == 0L -> "Hôm nay"
        d == 1L -> "Ngày mai"
        d == -1L -> "Hôm qua"
        d > 0 -> "Còn $d ngày"
        else -> "${-d} ngày trước"
    }
}

/** Ngày Tết Nguyên Đán sắp tới (hoặc hôm nay nếu hôm nay là mùng 1 Tết). */
fun nextTet(today: LocalDate): Pair<LocalDate, Int> {
    val lunarYear = today.toDayInfo().lunar.year
    for (y in lunarYear..lunarYear + 1) {
        val tet = LunarCalendar.lunarToSolar(1, 1, y)?.toLocalDate() ?: continue
        if (!tet.isBefore(today)) return tet to y
    }
    val fallback = LunarCalendar.lunarToSolar(1, 1, lunarYear + 2)!!.toLocalDate()
    return fallback to lunarYear + 2
}

/** Các ngày lễ trong khoảng [from, from + days). */
fun upcomingHolidays(from: LocalDate, days: Int): List<Pair<LocalDate, Holiday>> {
    val result = mutableListOf<Pair<LocalDate, Holiday>>()
    for (i in 0 until days) {
        val date = from.plusDays(i.toLong())
        date.toDayInfo().holidays.forEach { result += date to it }
    }
    return result
}

fun YearMonth.clampDay(day: Int): LocalDate = atDay(day.coerceIn(1, lengthOfMonth()))
