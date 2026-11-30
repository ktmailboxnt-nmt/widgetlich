package vn.widgetlich.lunar

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AlmanacTest {
    private fun jd(d: Int, m: Int, y: Int) = LunarCalendar.jdFromDate(d, m, y)

    @Test
    fun solarMonthChi() {
        // Sau Lập xuân (4/2/2026) là tháng Dần, sau Lập đông (7/11/2026) là tháng Hợi.
        assertEquals(2, Almanac.solarMonthChi(jd(10, 2, 2026)))
        assertEquals(1, Almanac.solarMonthChi(jd(1, 2, 2026)))
        assertEquals(11, Almanac.solarMonthChi(jd(30, 11, 2026)))
        assertEquals(0, Almanac.solarMonthChi(jd(20, 12, 2026)))
    }

    @Test
    fun trucKienWhenDayChiEqualsMonthChi() {
        for (j in jd(1, 1, 2025)..jd(31, 12, 2026)) {
            val kien = Almanac.truc(j).name == "Kiến"
            assertEquals(CanChi.dayChiIndex(j) == Almanac.solarMonthChi(j), kien)
        }
    }

    @Test
    fun napAm() {
        // 1/1/2000 là ngày Mậu Ngọ -> Thiên Thượng Hỏa.
        assertEquals("Thiên Thượng Hỏa", Almanac.napAm(jd(1, 1, 2000)))
        assertEquals("Mậu Ngọ", CanChi.dayName(jd(1, 1, 2000)))
    }

    @Test
    fun clashAndHarmony() {
        val j = jd(1, 1, 2000) // ngày Ngọ
        assertEquals("Tý", CanChi.CHI[Almanac.clashChi(j)])
        assertEquals(listOf("Mùi", "Tuất", "Dần"), Almanac.harmonyChi(j).map { CanChi.CHI[it] })
        assertTrue(Almanac.clashesWithBirthYear(j, 1984)) // Giáp Tý
    }

    @Test
    fun badDays() {
        assertEquals(listOf("Tam nương"), Almanac.badDayNames(LunarDate(3, 2, 2026)))
        assertEquals(listOf("Nguyệt kỵ", "Dương công kỵ nhật"), Almanac.badDayNames(LunarDate(5, 5, 2026)))
    }

    @Test
    fun findGoodDays() {
        val days = Almanac.findGoodDays(jd(1, 1, 2026), 365, Purpose.WEDDING)
        assertTrue(days.isNotEmpty())
        days.forEach {
            assertTrue(it.dayStar.isLucky)
            assertTrue(it.badDayNames.isEmpty())
            assertTrue(it.truc.name in setOf("Định", "Thành", "Khai"))
        }
        assertEquals(6, Almanac.unluckyHours(jd(1, 1, 2026)).size)
    }
}
