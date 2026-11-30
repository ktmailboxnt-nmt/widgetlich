package vn.widgetlich.lunar

import kotlin.math.floor

/** Thông tin Can Chi, giờ hoàng đạo, tiết khí... (lịch vạn niên). */
object CanChi {
    val CAN = listOf("Giáp", "Ất", "Bính", "Đinh", "Mậu", "Kỷ", "Canh", "Tân", "Nhâm", "Quý")
    val CHI = listOf("Tý", "Sửu", "Dần", "Mão", "Thìn", "Tỵ", "Ngọ", "Mùi", "Thân", "Dậu", "Tuất", "Hợi")
    val CON_GIAP = listOf("Chuột", "Trâu", "Hổ", "Mèo", "Rồng", "Rắn", "Ngựa", "Dê", "Khỉ", "Gà", "Chó", "Lợn")

    val TIET_KHI = listOf(
        "Xuân phân", "Thanh minh", "Cốc vũ", "Lập hạ", "Tiểu mãn", "Mang chủng",
        "Hạ chí", "Tiểu thử", "Đại thử", "Lập thu", "Xử thử", "Bạch lộ",
        "Thu phân", "Hàn lộ", "Sương giáng", "Lập đông", "Tiểu tuyết", "Đại tuyết",
        "Đông chí", "Tiểu hàn", "Đại hàn", "Lập xuân", "Vũ thủy", "Kinh trập",
    )

    /** 12 vị thần trực nhật; Thanh Long, Minh Đường, Kim Quỹ, Kim Đường, Ngọc Đường, Tư Mệnh là hoàng đạo. */
    val THAN_TRUC = listOf(
        "Thanh Long", "Minh Đường", "Thiên Hình", "Chu Tước", "Kim Quỹ", "Kim Đường",
        "Bạch Hổ", "Ngọc Đường", "Thiên Lao", "Huyền Vũ", "Tư Mệnh", "Câu Trận",
    )
    private val HOANG_DAO_INDEX = setOf(0, 1, 4, 5, 7, 10)

    private val GIO_HOANG_DAO = listOf(
        "110100101100", "001101001011", "110011010010",
        "101100110100", "001011001101", "010010110011",
    )

    fun yearName(lunarYear: Int): String = "${CAN[(lunarYear + 6) % 10]} ${CHI[(lunarYear + 8) % 12]}"

    fun zodiacAnimal(lunarYear: Int): String = CON_GIAP[(lunarYear + 8) % 12]

    fun monthName(lunarMonth: Int, lunarYear: Int, isLeap: Boolean = false): String {
        val name = "${CAN[(lunarYear * 12 + lunarMonth + 3) % 10]} ${CHI[(lunarMonth + 1) % 12]}"
        return if (isLeap) "$name (nhuận)" else name
    }

    fun dayName(jd: Int): String = "${CAN[(jd + 9) % 10]} ${CHI[(jd + 1) % 12]}"

    fun dayChiIndex(jd: Int): Int = (jd + 1) % 12

    /** Can Chi của giờ Tý (giờ đầu tiên) trong ngày. */
    fun firstHourName(jd: Int): String = "${CAN[(jd - 1) * 2 % 10]} ${CHI[0]}"

    data class LuckyHour(val chi: String, val startHour: Int, val endHour: Int) {
        val range: String get() = "%02d-%02d".format(startHour, endHour)
    }

    /** Các giờ hoàng đạo trong ngày (6 giờ). */
    fun luckyHours(jd: Int): List<LuckyHour> {
        val pattern = GIO_HOANG_DAO[dayChiIndex(jd) % 6]
        return (0 until 12).filter { pattern[it] == '1' }.map { i ->
            LuckyHour(CHI[i], (i * 2 + 23) % 24, (i * 2 + 1) % 24)
        }
    }

    data class DayStar(val name: String, val isLucky: Boolean)

    /** Ngày hoàng đạo / hắc đạo dựa vào tháng âm và địa chi của ngày. */
    fun dayStar(jd: Int, lunarMonth: Int): DayStar {
        val start = ((lunarMonth - 1) % 6) * 2 // chi của ngày Thanh Long
        val index = (dayChiIndex(jd) - start + 12) % 12
        return DayStar(THAN_TRUC[index], index in HOANG_DAO_INDEX)
    }

    private fun solarTermIndex(jd: Int): Int =
        floor(LunarCalendar.sunLongitudeDegrees(jd) / 15).toInt() % 24

    /** Tiết khí mà ngày jd đang thuộc về. */
    fun solarTerm(jd: Int): String = TIET_KHI[solarTermIndex(jd)]

    /** Tên tiết khí nếu tiết khí mới bắt đầu trong ngày jd, ngược lại null. */
    fun solarTermStartingOn(jd: Int): String? {
        val next = solarTermIndex(jd + 1)
        return if (next != solarTermIndex(jd)) TIET_KHI[next] else null
    }
}
