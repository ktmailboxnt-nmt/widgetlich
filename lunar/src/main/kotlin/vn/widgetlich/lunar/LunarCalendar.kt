package vn.widgetlich.lunar

import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/** Ngày dương lịch (Gregorian). */
data class SolarDate(val day: Int, val month: Int, val year: Int)

/** Ngày âm lịch Việt Nam. */
data class LunarDate(
    val day: Int,
    val month: Int,
    val year: Int,
    val isLeap: Boolean = false,
)

/**
 * Bộ chuyển đổi âm - dương lịch theo thuật toán thiên văn của Hồ Ngọc Đức,
 * mặc định múi giờ Việt Nam (UTC+7). Chạy hoàn toàn offline.
 */
object LunarCalendar {
    const val VN_TIMEZONE = 7.0

    private fun int(d: Double): Int = floor(d).toInt()

    /** Số ngày Julius (Julian Day Number) của một ngày dương lịch. */
    fun jdFromDate(dd: Int, mm: Int, yy: Int): Int {
        val a = (14 - mm) / 12
        val y = yy + 4800 - a
        val m = mm + 12 * a - 3
        var jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
        if (jd < 2299161) {
            jd = dd + (153 * m + 2) / 5 + 365 * y + y / 4 - 32083
        }
        return jd
    }

    fun jdToDate(jd: Int): SolarDate {
        val a: Int
        val b: Int
        val c: Int
        if (jd > 2299160) {
            a = jd + 32044
            b = (4 * a + 3) / 146097
            c = a - b * 146097 / 4
        } else {
            b = 0
            c = jd + 32082
        }
        val d = (4 * c + 3) / 1461
        val e = c - 1461 * d / 4
        val m = (5 * e + 2) / 153
        val day = e - (153 * m + 2) / 5 + 1
        val month = m + 3 - 12 * (m / 10)
        val year = b * 100 + d - 4800 + m / 10
        return SolarDate(day, month, year)
    }

    /** Thời điểm (JD, giờ UTC) của điểm Sóc thứ k tính từ 1/1/1900. */
    fun newMoon(k: Int): Double {
        val t = k / 1236.85
        val t2 = t * t
        val t3 = t2 * t
        val dr = PI / 180
        var jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * t2 - 0.000000155 * t3
        jd1 += 0.00033 * sin((166.56 + 132.87 * t - 0.009173 * t2) * dr)
        val m = 359.2242 + 29.10535608 * k - 0.0000333 * t2 - 0.00000347 * t3
        val mpr = 306.0253 + 385.81691806 * k + 0.0107306 * t2 + 0.00001236 * t3
        val f = 21.2964 + 390.67050646 * k - 0.0016528 * t2 - 0.00000239 * t3
        var c1 = (0.1734 - 0.000393 * t) * sin(m * dr) + 0.0021 * sin(2 * dr * m)
        c1 = c1 - 0.4068 * sin(mpr * dr) + 0.0161 * sin(dr * 2 * mpr)
        c1 -= 0.0004 * sin(dr * 3 * mpr)
        c1 = c1 + 0.0104 * sin(dr * 2 * f) - 0.0051 * sin(dr * (m + mpr))
        c1 = c1 - 0.0074 * sin(dr * (m - mpr)) + 0.0004 * sin(dr * (2 * f + m))
        c1 = c1 - 0.0004 * sin(dr * (2 * f - m)) - 0.0006 * sin(dr * (2 * f + mpr))
        c1 = c1 + 0.0010 * sin(dr * (2 * f - mpr)) + 0.0005 * sin(dr * (2 * mpr + m))
        val deltaT = if (t < -11) {
            0.001 + 0.000839 * t + 0.0002261 * t2 - 0.00000845 * t3 - 0.000000081 * t * t3
        } else {
            -0.000278 + 0.000265 * t + 0.000262 * t2
        }
        return jd1 + c1 - deltaT
    }

    /** Kinh độ mặt trời (radian, 0..2π) tại thời điểm JD (UTC). */
    fun sunLongitude(jdn: Double): Double {
        val t = (jdn - 2451545.0) / 36525
        val t2 = t * t
        val dr = PI / 180
        val m = 357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t * t2
        val l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2
        var dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * sin(dr * m)
        dl += (0.019993 - 0.000101 * t) * sin(dr * 2 * m) + 0.000290 * sin(dr * 3 * m)
        var l = (l0 + dl) * dr
        l -= PI * 2 * floor(l / (PI * 2))
        return l
    }

    private fun newMoonDay(k: Int, tz: Double): Int = int(newMoon(k) + 0.5 + tz / 24)

    /** Cung hoàng đạo (0..11, mỗi cung 30°) của mặt trời lúc 0h ngày dayNumber. */
    private fun sunLongitudeSector(dayNumber: Int, tz: Double): Int =
        int(sunLongitude(dayNumber - 0.5 - tz / 24) / PI * 6)

    /** Ngày bắt đầu tháng 11 âm lịch (tháng chứa Đông chí) của năm yy. */
    private fun lunarMonth11(yy: Int, tz: Double): Int {
        val off = jdFromDate(31, 12, yy) - 2415021
        val k = int(off / 29.530588853)
        var nm = newMoonDay(k, tz)
        if (sunLongitudeSector(nm, tz) >= 9) {
            nm = newMoonDay(k - 1, tz)
        }
        return nm
    }

    private fun leapMonthOffset(a11: Int, tz: Double): Int {
        val k = int((a11 - 2415021.076998695) / 29.530588853 + 0.5)
        var last: Int
        var i = 1
        var arc = sunLongitudeSector(newMoonDay(k + i, tz), tz)
        do {
            last = arc
            i++
            arc = sunLongitudeSector(newMoonDay(k + i, tz), tz)
        } while (arc != last && i < 14)
        return i - 1
    }

    fun solarToLunar(dd: Int, mm: Int, yy: Int, tz: Double = VN_TIMEZONE): LunarDate {
        val dayNumber = jdFromDate(dd, mm, yy)
        val k = int((dayNumber - 2415021.076998695) / 29.530588853)
        // Tìm ngày Sóc gần nhất không sau dayNumber.
        var kk = k + 1
        var monthStart = newMoonDay(kk, tz)
        while (monthStart > dayNumber) {
            kk--
            monthStart = newMoonDay(kk, tz)
        }
        while (newMoonDay(kk + 1, tz) <= dayNumber) {
            kk++
            monthStart = newMoonDay(kk, tz)
        }
        var a11 = lunarMonth11(yy, tz)
        var b11 = a11
        var lunarYear: Int
        if (a11 >= monthStart) {
            lunarYear = yy
            a11 = lunarMonth11(yy - 1, tz)
        } else {
            lunarYear = yy + 1
            b11 = lunarMonth11(yy + 1, tz)
        }
        val lunarDay = dayNumber - monthStart + 1
        val diff = int((monthStart - a11) / 29.0)
        var lunarLeap = false
        var lunarMonth = diff + 11
        if (b11 - a11 > 365) {
            val leapMonthDiff = leapMonthOffset(a11, tz)
            if (diff >= leapMonthDiff) {
                lunarMonth = diff + 10
                if (diff == leapMonthDiff) lunarLeap = true
            }
        }
        if (lunarMonth > 12) lunarMonth -= 12
        if (lunarMonth >= 11 && diff < 4) lunarYear -= 1
        return LunarDate(lunarDay, lunarMonth, lunarYear, lunarLeap)
    }

    fun solarToLunar(date: SolarDate): LunarDate = solarToLunar(date.day, date.month, date.year)

    /**
     * Đổi ngày âm sang dương. Trả về null nếu ngày không tồn tại
     * (ví dụ tháng nhuận không có trong năm đó, hoặc ngày 30 của tháng thiếu).
     */
    fun lunarToSolar(
        lunarDay: Int,
        lunarMonth: Int,
        lunarYear: Int,
        isLeap: Boolean = false,
        tz: Double = VN_TIMEZONE,
    ): SolarDate? {
        if (lunarDay !in 1..30 || lunarMonth !in 1..12) return null
        val a11: Int
        val b11: Int
        if (lunarMonth < 11) {
            a11 = lunarMonth11(lunarYear - 1, tz)
            b11 = lunarMonth11(lunarYear, tz)
        } else {
            a11 = lunarMonth11(lunarYear, tz)
            b11 = lunarMonth11(lunarYear + 1, tz)
        }
        val k = int(0.5 + (a11 - 2415021.076998695) / 29.530588853)
        var off = lunarMonth - 11
        if (off < 0) off += 12
        if (b11 - a11 > 365) {
            val leapOff = leapMonthOffset(a11, tz)
            var leapMonth = leapOff - 2
            if (leapMonth < 0) leapMonth += 12
            if (isLeap && lunarMonth != leapMonth) {
                return null
            } else if (isLeap || off >= leapOff) {
                off += 1
            }
        } else if (isLeap) {
            return null
        }
        val monthStart = newMoonDay(k + off, tz)
        val result = jdToDate(monthStart + lunarDay - 1)
        // Kiểm tra ngày 30 có thật sự thuộc tháng này không (tháng thiếu chỉ có 29 ngày).
        val check = solarToLunar(result.day, result.month, result.year, tz)
        if (check.day != lunarDay || check.month != lunarMonth || check.isLeap != isLeap) return null
        return result
    }

    /** Số ngày của tháng âm lịch (29 hoặc 30). */
    fun lunarMonthLength(lunarMonth: Int, lunarYear: Int, isLeap: Boolean = false): Int =
        if (lunarToSolar(30, lunarMonth, lunarYear, isLeap) != null) 30 else 29

    /** Tháng nhuận của năm âm lịch (1..12), hoặc 0 nếu năm không nhuận. */
    fun leapMonthOfYear(lunarYear: Int): Int {
        for (m in 1..12) {
            if (lunarToSolar(1, m, lunarYear, isLeap = true) != null) return m
        }
        return 0
    }

    /** Kinh độ mặt trời (độ) lúc 0h giờ địa phương của ngày jd. */
    fun sunLongitudeDegrees(jd: Int, tz: Double = VN_TIMEZONE): Double =
        sunLongitude(jd - 0.5 - tz / 24) * 180 / PI

    /** Tuổi trăng (số ngày kể từ Sóc gần nhất) lúc 12h trưa giờ địa phương. */
    fun moonAge(jd: Int, tz: Double = VN_TIMEZONE): Double {
        val noonUtc = jd - tz / 24 // JD 12h trưa giờ địa phương
        var k = int((noonUtc - 2415021.076998695) / 29.530588853)
        while (newMoon(k + 1) <= noonUtc) k++
        while (newMoon(k) > noonUtc) k--
        return noonUtc - newMoon(k)
    }
}
