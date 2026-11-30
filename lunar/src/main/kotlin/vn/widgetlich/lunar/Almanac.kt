package vn.widgetlich.lunar

import kotlin.math.floor

/** Việc cần xem ngày. */
enum class Purpose(val label: String, val emoji: String) {
    WEDDING("Cưới hỏi", "💍"),
    OPENING("Khai trương", "🏪"),
    TRAVEL("Xuất hành", "🧳"),
    CONSTRUCTION("Động thổ, xây nhà", "🏗️"),
    MOVING("Nhập trạch, về nhà mới", "🏠"),
    CONTRACT("Ký kết, giao dịch", "🤝"),
}

enum class DayRating(val label: String) { GOOD("Ngày tốt"), NORMAL("Ngày bình thường"), BAD("Ngày xấu") }

/** Một trong 12 Trực (Kiến, Trừ, Mãn...). */
data class Truc(
    val name: String,
    val good: String,
    val bad: String,
    /** +1 trực tốt, 0 trung bình, -1 trực xấu. */
    val score: Int,
)

/**
 * Lịch vạn sự: thông tin xem ngày tốt xấu theo quan niệm dân gian
 * (12 Trực, ngày kỵ, ngũ hành nạp âm, hướng xuất hành, tuổi xung hợp).
 */
object Almanac {
    val TRUC = listOf(
        Truc("Kiến", "Xuất hành, khai trương, nhậm chức, cầu tài", "Động thổ, đào giếng, an táng", 0),
        Truc("Trừ", "Chữa bệnh, cúng giải hạn, dọn dẹp nhà cửa", "Cưới hỏi, đi xa, ký kết lớn", 1),
        Truc("Mãn", "Cúng tế, cầu tài, khai trương, nhập kho", "Kiện tụng, nhậm chức, dọn nhà", 0),
        Truc("Bình", "Sửa nhà, làm đường, động thổ, việc thường ngày", "Đào mương, khai trương lớn", 0),
        Truc("Định", "Cưới hỏi, ký kết, nhập học, nhập trạch", "Kiện tụng, xuất hành xa", 1),
        Truc("Chấp", "Xây dựng, động thổ, trồng cây, tuyển người", "Xuất hành, dời nhà, mở kho", 1),
        Truc("Phá", "Phá dỡ nhà cũ, chữa bệnh", "Cưới hỏi, khai trương, ký kết, xuất hành", -1),
        Truc("Nguy", "Cúng tế, cầu an", "Leo cao, đi sông nước, khởi công việc lớn", -1),
        Truc("Thành", "Hầu hết mọi việc: cưới hỏi, khai trương, nhập trạch, xuất hành", "Kiện tụng, tranh chấp", 1),
        Truc("Thu", "Thu tiền, thu hoạch, nhập kho, giao dịch", "An táng, khai trương, đi xa", 0),
        Truc("Khai", "Khai trương, cưới hỏi, động thổ, nhậm chức, xuất hành", "An táng, chôn cất", 1),
        Truc("Bế", "Đắp đê, lấp hố, an táng, sửa chữa nhỏ", "Xuất hành, khai trương, chữa mắt", -1),
    )

    private val PURPOSE_TRUC = mapOf(
        Purpose.WEDDING to setOf("Định", "Thành", "Khai"),
        Purpose.OPENING to setOf("Kiến", "Mãn", "Thành", "Khai"),
        Purpose.TRAVEL to setOf("Kiến", "Thành", "Khai"),
        Purpose.CONSTRUCTION to setOf("Bình", "Chấp", "Thành", "Khai"),
        Purpose.MOVING to setOf("Mãn", "Định", "Thành", "Khai"),
        Purpose.CONTRACT to setOf("Mãn", "Định", "Thành", "Khai", "Thu"),
    )

    val NAP_AM = listOf(
        "Hải Trung Kim", "Lô Trung Hỏa", "Đại Lâm Mộc", "Lộ Bàng Thổ", "Kiếm Phong Kim",
        "Sơn Đầu Hỏa", "Giản Hạ Thủy", "Thành Đầu Thổ", "Bạch Lạp Kim", "Dương Liễu Mộc",
        "Tuyền Trung Thủy", "Ốc Thượng Thổ", "Tích Lịch Hỏa", "Tùng Bách Mộc", "Trường Lưu Thủy",
        "Sa Trung Kim", "Sơn Hạ Hỏa", "Bình Địa Mộc", "Bích Thượng Thổ", "Kim Bạch Kim",
        "Phú Đăng Hỏa", "Thiên Hà Thủy", "Đại Trạch Thổ", "Thoa Xuyến Kim", "Tang Đố Mộc",
        "Đại Khê Thủy", "Sa Trung Thổ", "Thiên Thượng Hỏa", "Thạch Lựu Mộc", "Đại Hải Thủy",
    )

    // Hỷ thần và Tài thần theo Can ngày (Giáp..Quý).
    private val HY_THAN = listOf(
        "Đông Bắc", "Tây Bắc", "Tây Nam", "Chính Nam", "Đông Nam",
        "Đông Bắc", "Tây Bắc", "Tây Nam", "Chính Nam", "Đông Nam",
    )
    private val TAI_THAN = listOf(
        "Đông Nam", "Đông Nam", "Chính Đông", "Chính Đông", "Chính Bắc",
        "Chính Nam", "Tây Nam", "Tây Nam", "Chính Tây", "Tây Bắc",
    )

    private val TAM_NUONG = setOf(3, 7, 13, 18, 22, 27)
    private val NGUYET_KY = setOf(5, 14, 23)
    private val DUONG_CONG = setOf(
        13 to 1, 11 to 2, 9 to 3, 7 to 4, 5 to 5, 3 to 6, 8 to 7,
        27 to 7, 25 to 8, 23 to 9, 21 to 10, 19 to 11, 17 to 12,
    )

    /** Địa chi của tháng tiết khí (Lập xuân bắt đầu tháng Dần). */
    fun solarMonthChi(jd: Int): Int {
        // Lấy kinh độ mặt trời cuối ngày: ngày giao tiết tính theo tháng mới.
        val longitude = LunarCalendar.sunLongitudeDegrees(jd + 1)
        return (floor(((longitude + 45) % 360) / 30).toInt() + 2) % 12
    }

    fun truc(jd: Int): Truc {
        val index = (CanChi.dayChiIndex(jd) - solarMonthChi(jd) + 12) % 12
        return TRUC[index]
    }

    /** Vị trí trong vòng 60 Hoa Giáp (0 = Giáp Tý) của ngày. */
    fun sexagenaryIndex(jd: Int): Int = (jd + 49) % 60

    fun napAm(jd: Int): String = NAP_AM[sexagenaryIndex(jd) / 2]

    fun hyThan(jd: Int): String = HY_THAN[(jd + 9) % 10]
    fun taiThan(jd: Int): String = TAI_THAN[(jd + 9) % 10]

    /** Các ngày kỵ dân gian (Tam nương, Nguyệt kỵ, Dương công kỵ nhật). */
    fun badDayNames(lunar: LunarDate): List<String> = buildList {
        if (lunar.day in TAM_NUONG) add("Tam nương")
        if (lunar.day in NGUYET_KY) add("Nguyệt kỵ")
        if (!lunar.isLeap && (lunar.day to lunar.month) in DUONG_CONG) add("Dương công kỵ nhật")
    }

    /** Chi bị xung với ngày (lục xung). */
    fun clashChi(jd: Int): Int = (CanChi.dayChiIndex(jd) + 6) % 12

    /** Các chi hợp với ngày: lục hợp và tam hợp. */
    fun harmonyChi(jd: Int): List<Int> {
        val chi = CanChi.dayChiIndex(jd)
        return listOf((13 - chi) % 12, (chi + 4) % 12, (chi + 8) % 12)
    }

    /** Ngày có xung với tuổi (năm sinh âm lịch) không. */
    fun clashesWithBirthYear(jd: Int, birthYear: Int): Boolean =
        clashChi(jd) == (birthYear + 8) % 12

    fun score(jd: Int, lunar: LunarDate): Int {
        var score = if (CanChi.dayStar(jd, lunar.month).isLucky) 2 else -1
        score += truc(jd).score
        score += if (Stars28.of(jd).isGood) 1 else -1
        val bad = badDayNames(lunar)
        if ("Tam nương" in bad) score -= 2
        if ("Nguyệt kỵ" in bad) score -= 1
        if ("Dương công kỵ nhật" in bad) score -= 2
        return score
    }

    fun rating(jd: Int, lunar: LunarDate): DayRating {
        val s = score(jd, lunar)
        return when {
            s >= 2 -> DayRating.GOOD
            s >= 0 -> DayRating.NORMAL
            else -> DayRating.BAD
        }
    }

    /** Ngày có hợp để làm việc [purpose] không. */
    fun isGoodFor(jd: Int, lunar: LunarDate, purpose: Purpose, birthYear: Int? = null): Boolean {
        if (!CanChi.dayStar(jd, lunar.month).isLucky) return false
        if (badDayNames(lunar).isNotEmpty()) return false
        if (truc(jd).name !in PURPOSE_TRUC.getValue(purpose)) return false
        if (birthYear != null && clashesWithBirthYear(jd, birthYear)) return false
        return true
    }

    /** Các việc hợp làm trong ngày. */
    fun goodPurposes(jd: Int, lunar: LunarDate): List<Purpose> =
        Purpose.entries.filter { isGoodFor(jd, lunar, it) }

    /** Tìm các ngày tốt cho [purpose] trong [days] ngày kể từ jdStart. */
    fun findGoodDays(jdStart: Int, days: Int, purpose: Purpose, birthYear: Int? = null): List<DayInfo> =
        (jdStart until jdStart + days)
            .map { DayInfo.ofJd(it) }
            .filter { isGoodFor(it.jd, it.lunar, purpose, birthYear) }

    /** Các giờ hắc đạo (giờ xấu) trong ngày. */
    fun unluckyHours(jd: Int): List<CanChi.LuckyHour> {
        val lucky = CanChi.luckyHours(jd).map { it.chi }.toSet()
        return (0 until 12).filter { CanChi.CHI[it] !in lucky }.map { i ->
            CanChi.LuckyHour(CanChi.CHI[i], (i * 2 + 23) % 24, (i * 2 + 1) % 24)
        }
    }
}
