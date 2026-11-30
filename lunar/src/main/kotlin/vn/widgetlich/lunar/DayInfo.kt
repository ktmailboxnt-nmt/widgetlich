package vn.widgetlich.lunar

/** Toàn bộ thông tin âm lịch của một ngày dương lịch. */
data class DayInfo(
    val solar: SolarDate,
    val lunar: LunarDate,
    val jd: Int,
) {
    /** 0 = Thứ Hai ... 6 = Chủ Nhật. */
    val dayOfWeekIndex: Int get() = jd % 7

    val dayOfWeekName: String get() = WEEKDAYS[dayOfWeekIndex]

    val dayCanChi: String get() = CanChi.dayName(jd)
    val monthCanChi: String get() = CanChi.monthName(lunar.month, lunar.year, lunar.isLeap)
    val yearCanChi: String get() = CanChi.yearName(lunar.year)
    val zodiacAnimal: String get() = CanChi.zodiacAnimal(lunar.year)
    val luckyHours: List<CanChi.LuckyHour> get() = CanChi.luckyHours(jd)
    val dayStar: CanChi.DayStar get() = CanChi.dayStar(jd, lunar.month)
    val solarTerm: String get() = CanChi.solarTerm(jd)
    val solarTermStart: String? get() = CanChi.solarTermStartingOn(jd)
    val moonPhase: MoonPhase get() = MoonPhase.ofJd(jd)
    val holidays: List<Holiday> get() = Holidays.holidaysOn(solar, lunar)

    // Lịch vạn sự
    val mansion: Mansion get() = Stars28.of(jd)
    val proverb: String get() = Proverbs.forDay(jd)
    val truc: Truc get() = Almanac.truc(jd)
    val napAm: String get() = Almanac.napAm(jd)
    val rating: DayRating get() = Almanac.rating(jd, lunar)
    val badDayNames: List<String> get() = Almanac.badDayNames(lunar)
    val goodPurposes: List<Purpose> get() = Almanac.goodPurposes(jd, lunar)
    val unluckyHours: List<CanChi.LuckyHour> get() = Almanac.unluckyHours(jd)
    val clashChiName: String get() = CanChi.CHI[Almanac.clashChi(jd)]
    val harmonyChiNames: List<String> get() = Almanac.harmonyChi(jd).map { CanChi.CHI[it] }

    /** Ví dụ "10/10" hoặc "1/4N" cho tháng nhuận. */
    val lunarShort: String get() = "${lunar.day}/${lunar.month}${if (lunar.isLeap) "N" else ""}"

    val lunarMonthName: String
        get() = (if (lunar.isLeap) "Nhuận " else "") + LUNAR_MONTH_NAMES[lunar.month - 1]

    /** Ví dụ "Mùng 5 tháng Giêng" / "Ngày 15 tháng Tám". */
    val lunarLongText: String
        get() {
            val dayText = if (lunar.day <= 10) "Mùng ${lunar.day}" else "Ngày ${lunar.day}"
            return "$dayText tháng ${lunarMonthName.replaceFirstChar { it.lowercase() }}"
        }

    companion object {
        val WEEKDAYS = listOf("Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ Nhật")
        val WEEKDAYS_SHORT = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
        val LUNAR_MONTH_NAMES = listOf(
            "Giêng", "Hai", "Ba", "Tư", "Năm", "Sáu", "Bảy", "Tám", "Chín", "Mười", "Mười Một", "Chạp",
        )

        fun of(day: Int, month: Int, year: Int): DayInfo {
            val solar = SolarDate(day, month, year)
            return DayInfo(solar, LunarCalendar.solarToLunar(solar), LunarCalendar.jdFromDate(day, month, year))
        }

        fun ofJd(jd: Int): DayInfo {
            val solar = LunarCalendar.jdToDate(jd)
            return DayInfo(solar, LunarCalendar.solarToLunar(solar), jd)
        }
    }
}
