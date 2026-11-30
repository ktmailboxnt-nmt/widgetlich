package vn.widgetlich.lunar

data class Holiday(
    val name: String,
    /** Ngày nghỉ lễ chính thức theo Bộ luật Lao động. */
    val isDayOff: Boolean = false,
    val isLunar: Boolean = false,
)

/** Các ngày lễ, Tết của Việt Nam. */
object Holidays {
    private val SOLAR = mapOf(
        (1 to 1) to Holiday("Tết Dương lịch", isDayOff = true),
        (3 to 2) to Holiday("Thành lập Đảng CSVN"),
        (14 to 2) to Holiday("Lễ Tình nhân"),
        (27 to 2) to Holiday("Thầy thuốc Việt Nam"),
        (8 to 3) to Holiday("Quốc tế Phụ nữ"),
        (26 to 3) to Holiday("Thành lập Đoàn TNCS HCM"),
        (30 to 4) to Holiday("Giải phóng miền Nam", isDayOff = true),
        (1 to 5) to Holiday("Quốc tế Lao động", isDayOff = true),
        (19 to 5) to Holiday("Ngày sinh Chủ tịch Hồ Chí Minh"),
        (1 to 6) to Holiday("Quốc tế Thiếu nhi"),
        (28 to 6) to Holiday("Gia đình Việt Nam"),
        (27 to 7) to Holiday("Thương binh Liệt sĩ"),
        (19 to 8) to Holiday("Cách mạng Tháng Tám"),
        (2 to 9) to Holiday("Quốc khánh", isDayOff = true),
        (10 to 10) to Holiday("Giải phóng Thủ đô"),
        (20 to 10) to Holiday("Phụ nữ Việt Nam"),
        (31 to 10) to Holiday("Halloween"),
        (20 to 11) to Holiday("Nhà giáo Việt Nam"),
        (22 to 12) to Holiday("Quân đội Nhân dân Việt Nam"),
        (24 to 12) to Holiday("Đêm Giáng sinh"),
        (25 to 12) to Holiday("Lễ Giáng sinh"),
    )

    private val LUNAR = mapOf(
        (1 to 1) to Holiday("Tết Nguyên Đán", isDayOff = true, isLunar = true),
        (2 to 1) to Holiday("Mùng 2 Tết", isDayOff = true, isLunar = true),
        (3 to 1) to Holiday("Mùng 3 Tết", isDayOff = true, isLunar = true),
        (15 to 1) to Holiday("Rằm tháng Giêng", isLunar = true),
        (3 to 3) to Holiday("Tết Hàn thực", isLunar = true),
        (10 to 3) to Holiday("Giỗ Tổ Hùng Vương", isDayOff = true, isLunar = true),
        (15 to 4) to Holiday("Lễ Phật Đản", isLunar = true),
        (5 to 5) to Holiday("Tết Đoan Ngọ", isLunar = true),
        (15 to 7) to Holiday("Lễ Vu Lan", isLunar = true),
        (15 to 8) to Holiday("Tết Trung Thu", isLunar = true),
        (9 to 9) to Holiday("Tết Trùng Cửu", isLunar = true),
        (10 to 10) to Holiday("Tết Thường Tân", isLunar = true),
        (15 to 10) to Holiday("Tết Hạ Nguyên", isLunar = true),
        (23 to 12) to Holiday("Ông Công Ông Táo", isLunar = true),
    )

    fun holidaysOn(solar: SolarDate, lunar: LunarDate): List<Holiday> {
        val result = mutableListOf<Holiday>()
        if (!lunar.isLeap) {
            LUNAR[lunar.day to lunar.month]?.let(result::add)
            // Giao thừa: ngày cuối cùng của tháng Chạp (29 hoặc 30).
            if (lunar.month == 12) {
                val next = nextDay(solar)
                val nextLunar = LunarCalendar.solarToLunar(next)
                if (nextLunar.day == 1 && nextLunar.month == 1) {
                    result += Holiday("Giao thừa", isDayOff = true, isLunar = true)
                }
            }
        }
        SOLAR[solar.day to solar.month]?.let(result::add)
        return result
    }

    fun holidaysOn(solar: SolarDate): List<Holiday> =
        holidaysOn(solar, LunarCalendar.solarToLunar(solar))

    private fun nextDay(d: SolarDate): SolarDate =
        LunarCalendar.jdToDate(LunarCalendar.jdFromDate(d.day, d.month, d.year) + 1)
}
