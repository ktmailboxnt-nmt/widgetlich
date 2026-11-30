package vn.widgetlich.lunar

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExtrasTest {
    private fun jd(d: Int, m: Int, y: Int) = LunarCalendar.jdFromDate(d, m, y)

    @Test
    fun stars28() {
        assertEquals("Tất", Stars28.of(jd(1, 1, 2024)).short)
        assertEquals("Chủy", Stars28.of(jd(2, 1, 2024)).short)
        assertEquals("Trương", Stars28.of(jd(8, 1, 2024)).short)
        assertEquals(14, Stars28.ALL.count { it.isGood })
    }

    @Test
    fun ages() {
        assertEquals("Hải Trung Kim", Age(1984).napAm)
        assertEquals(Element.KIM, Age(1984).element)
        assertEquals("Giáp Tý", Age(1984).name)
        assertEquals(Element.THO, Age(1990).element) // Canh Ngọ - Lộ Bàng Thổ
    }

    @Test
    fun compatibility() {
        // Tý – Sửu lục hợp; Tý – Ngọ lục xung.
        val good = AgeCheck.compatibility(Age(1984), Age(1985))
        val bad = AgeCheck.compatibility(Age(1984), Age(1990))
        assertTrue(good.details.any { it.second.contains("lục hợp") })
        assertTrue(bad.details.any { it.second.contains("lục xung") })
        assertTrue(good.score > bad.score)
        assertTrue(good.score in 0..10 && bad.score in 0..10)
        // Giáp – Canh xung, Giáp – Kỷ hợp.
        assertTrue(AgeCheck.compatibility(Age(1984), Age(1990)).details.any { it.second.contains("xung khắc") })
        assertTrue(AgeCheck.compatibility(Age(1984), Age(1989)).details.any { it.second.contains("tương hợp") })
    }

    @Test
    fun buildCheck() {
        assertEquals(37, AgeCheck.ageMu(1990, 2026))
        assertEquals("Kim Lâu Thân (hại bản thân)", AgeCheck.kimLau(37))
        assertNull(AgeCheck.kimLau(38))
        // Tuổi Tý (Thân Tý Thìn) phạm Tam tai các năm Dần, Mão, Thìn.
        assertTrue(AgeCheck.isTamTai(1984, 2022))
        assertTrue(AgeCheck.isTamTai(1984, 2024))
        assertFalse(AgeCheck.isTamTai(1984, 2025))
        assertEquals(0, AgeCheck.hoangOcIndex(10))
        assertEquals(5, AgeCheck.hoangOcIndex(60))
        assertEquals(0, AgeCheck.hoangOcIndex(70))
        assertEquals(1, AgeCheck.hoangOcIndex(11))
    }

    @Test
    fun recurrence() {
        val from = jd(30, 11, 2026)
        // Rằm hằng tháng âm lịch.
        val ram = RecurrenceRule(15, 1, isLunar = true, repeat = Repeat.MONTHLY)
        val next = ram.nextOccurrence(from)!!
        assertEquals(15, DayInfo.ofJd(next).lunar.day)
        assertTrue(next >= from)
        // Một lần, đã qua.
        assertNull(RecurrenceRule(1, 1, false, Repeat.ONCE, year = 2020).nextOccurrence(from))
        // Ngày 31 hằng tháng dương lịch lùi về 30/11.
        assertEquals(jd(30, 11, 2026), RecurrenceRule(31, 1, false, Repeat.MONTHLY).nextOccurrence(from))
        // Hằng năm âm lịch: Tết.
        assertEquals(jd(6, 2, 2027), RecurrenceRule(1, 1, true).nextOccurrence(from))
        // occursOn khớp với nextOccurrence trên cả năm.
        val rules = listOf(
            ram,
            RecurrenceRule(30, 12, true),
            RecurrenceRule(1, 1, true, Repeat.MONTHLY),
            RecurrenceRule(29, 2, false),
            RecurrenceRule(10, 3, true, Repeat.ONCE, year = 2027),
        )
        for (rule in rules) {
            var j = from
            repeat(5) {
                val n = rule.nextOccurrence(j) ?: return@repeat
                assertTrue(rule.occursOn(DayInfo.ofJd(n)), "$rule @ $n")
                for (k in j until n) assertFalse(rule.occursOn(DayInfo.ofJd(k)), "$rule early @ $k")
                j = n + 1
            }
        }
    }

    @Test
    fun ics() {
        val ics = Ics.build(listOf(IcsEvent("a@x", "Giỗ ông; nội, 1", SolarDate(31, 12, 2026))))
        assertTrue(ics.contains("DTSTART;VALUE=DATE:20261231\r\n"))
        assertTrue(ics.contains("DTEND;VALUE=DATE:20270101\r\n"))
        assertTrue(ics.contains("SUMMARY:Giỗ ông\\; nội\\, 1\r\n"))
        assertTrue(ics.startsWith("BEGIN:VCALENDAR\r\n") && ics.endsWith("END:VCALENDAR\r\n"))
    }
}
