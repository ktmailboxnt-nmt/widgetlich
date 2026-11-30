package vn.widgetlich.lunar

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LunarCalendarTest {
    private val tet = mapOf(
        1985 to SolarDate(21, 1, 1985), // VN đón Tết sớm hơn Trung Quốc một tháng
        2020 to SolarDate(25, 1, 2020),
        2021 to SolarDate(12, 2, 2021),
        2022 to SolarDate(1, 2, 2022),
        2023 to SolarDate(22, 1, 2023),
        2024 to SolarDate(10, 2, 2024),
        2025 to SolarDate(29, 1, 2025),
        2026 to SolarDate(17, 2, 2026),
        2027 to SolarDate(6, 2, 2027),
        2028 to SolarDate(26, 1, 2028),
        2029 to SolarDate(13, 2, 2029),
        2030 to SolarDate(2, 2, 2030), // Sóc lúc 23h07 giờ VN nên sớm hơn TQ một ngày
    )

    @Test
    fun tetNguyenDan() {
        for ((year, date) in tet) {
            assertEquals(LunarDate(1, 1, year), LunarCalendar.solarToLunar(date), "Tết $year")
            assertEquals(date, LunarCalendar.lunarToSolar(1, 1, year), "Tết $year (ngược)")
        }
    }

    @Test
    fun leapMonths() {
        assertEquals(4, LunarCalendar.leapMonthOfYear(2020))
        assertEquals(2, LunarCalendar.leapMonthOfYear(2023))
        assertEquals(6, LunarCalendar.leapMonthOfYear(2025))
        assertEquals(5, LunarCalendar.leapMonthOfYear(2028))
        assertEquals(0, LunarCalendar.leapMonthOfYear(2024))
        assertEquals(0, LunarCalendar.leapMonthOfYear(2026))
        assertNull(LunarCalendar.lunarToSolar(1, 3, 2024, isLeap = true))
    }

    @Test
    fun knownDates() {
        assertEquals(SolarDate(6, 10, 2025), LunarCalendar.lunarToSolar(15, 8, 2025)) // Trung Thu
        assertEquals(SolarDate(26, 4, 2026), LunarCalendar.lunarToSolar(10, 3, 2026)) // Giỗ Tổ
        assertEquals(SolarDate(18, 4, 2024), LunarCalendar.lunarToSolar(10, 3, 2024))
    }

    @Test
    fun roundTripEveryDay() {
        val start = LunarCalendar.jdFromDate(1, 1, 1950)
        val end = LunarCalendar.jdFromDate(31, 12, 2100)
        for (jd in start..end) {
            val s = LunarCalendar.jdToDate(jd)
            assertEquals(jd, LunarCalendar.jdFromDate(s.day, s.month, s.year))
            val l = LunarCalendar.solarToLunar(s)
            assertTrue(l.day in 1..30 && l.month in 1..12, "$s -> $l")
            assertEquals(s, LunarCalendar.lunarToSolar(l.day, l.month, l.year, l.isLeap), "$s -> $l")
        }
    }

    @Test
    fun canChi() {
        val jd = LunarCalendar.jdFromDate(1, 1, 2000)
        assertEquals("Mậu Ngọ", CanChi.dayName(jd))
        assertEquals("Giáp Thìn", CanChi.yearName(2024))
        assertEquals("Bính Ngọ", CanChi.yearName(2026))
        assertEquals("Bính Dần", CanChi.monthName(1, 2024))
        assertEquals(6, CanChi.luckyHours(jd).size)
    }

    @Test
    fun solarTerms() {
        // Đông chí 2025 rơi vào 21/12, Lập xuân 2026 rơi vào 4/2.
        assertEquals("Đông chí", CanChi.solarTermStartingOn(LunarCalendar.jdFromDate(21, 12, 2025)))
        assertEquals("Lập xuân", CanChi.solarTermStartingOn(LunarCalendar.jdFromDate(4, 2, 2026)))
        assertNull(CanChi.solarTermStartingOn(LunarCalendar.jdFromDate(20, 12, 2025)))
        assertEquals("Đông chí", CanChi.solarTerm(LunarCalendar.jdFromDate(25, 12, 2025)))
    }

    @Test
    fun holidaysAndGiaoThua() {
        val tet2026 = DayInfo.of(17, 2, 2026)
        assertTrue(tet2026.holidays.any { it.name == "Tết Nguyên Đán" })
        val eve = DayInfo.of(16, 2, 2026)
        assertTrue(eve.holidays.any { it.name == "Giao thừa" })
        assertEquals("Thứ Ba", tet2026.dayOfWeekName)
        assertEquals(MoonPhase.FULL, DayInfo.ofJd(LunarCalendar.jdFromDate(6, 10, 2025)).moonPhase)
    }
}
