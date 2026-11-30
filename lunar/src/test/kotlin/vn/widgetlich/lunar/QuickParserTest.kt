package vn.widgetlich.lunar

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class QuickParserTest {
    // Thứ Hai 30/11/2026
    private val today = LunarCalendar.jdFromDate(30, 11, 2026)
    private fun p(s: String) = QuickParser.parse(s, today)

    @Test
    fun gio() {
        val e = p("Giỗ ông nội 10/3 âm, nhắc trước 3 ngày")
        assertEquals("Giỗ ông nội", e.title)
        assertEquals("GIO", e.kind)
        assertEquals(RecurrenceRule(10, 3, true, Repeat.YEARLY), e.rule)
        assertEquals(3, e.remindDaysBefore)
    }

    @Test
    fun noDiacritics() {
        val e = p("gio ba ngoai mung 5 thang chap")
        assertEquals("gio ba ngoai".replaceFirstChar { it.uppercase() }, e.title)
        assertEquals(RecurrenceRule(5, 12, true, Repeat.YEARLY), e.rule)
    }

    @Test
    fun birthdayLunarWords() {
        val e = p("Sinh nhật mẹ mùng 5 tháng giêng")
        assertEquals("Sinh nhật mẹ", e.title)
        assertEquals("BIRTHDAY", e.kind)
        assertEquals(RecurrenceRule(5, 1, true, Repeat.YEARLY), e.rule)
    }

    @Test
    fun monthlyWorship() {
        val e = p("Cúng rằm hằng tháng 18h")
        assertEquals(RecurrenceRule(15, 1, true, Repeat.MONTHLY), e.rule)
        assertEquals(18, e.hour)
        assertEquals("WORSHIP", e.kind)
    }

    @Test
    fun weekdayAndTime() {
        val e = p("Họp phụ huynh 8h sáng thứ 6")
        assertEquals("Họp phụ huynh", e.title)
        assertEquals("WORK", e.kind)
        assertEquals(8, e.hour)
        assertEquals(0, e.minute)
        // Thứ Sáu gần nhất sau Thứ Hai 30/11/2026 là 4/12/2026.
        assertEquals(RecurrenceRule(4, 12, false, Repeat.ONCE, year = 2026), e.rule)
    }

    @Test
    fun tomorrowAfternoon() {
        val e = p("Đi khám răng ngày mai 2h30 chiều")
        assertEquals("Đi khám răng", e.title)
        assertEquals(14, e.hour)
        assertEquals(30, e.minute)
        assertEquals(RecurrenceRule(1, 12, false, Repeat.ONCE, year = 2026), e.rule)
    }

    @Test
    fun solarAnniversaryAndOnce() {
        assertEquals(RecurrenceRule(20, 10, false, Repeat.YEARLY), p("Kỷ niệm ngày cưới 20/10").rule)
        // Ngày dương không lặp: chọn lần sắp tới (15/1/2027).
        assertEquals(RecurrenceRule(15, 1, false, Repeat.ONCE, year = 2027), p("Nộp hồ sơ 15/1").rule)
        assertEquals(RecurrenceRule(3, 2, false, Repeat.ONCE, year = 2027), p("Bay vào Sài Gòn 3/2/2027 7:15").rule)
        assertEquals(7, p("Bay vào Sài Gòn 3/2/2027 7:15").hour)
    }

    @Test
    fun remindWeek() {
        assertEquals(7, p("Sinh nhật bố 12/8 âm nhắc trước 1 tuần").remindDaysBefore)
    }

    @Test
    fun noDate() {
        val e = p("Mua quà cho bé")
        assertNull(e.rule)
        assertEquals("Mua quà cho bé", e.title)
    }
}
