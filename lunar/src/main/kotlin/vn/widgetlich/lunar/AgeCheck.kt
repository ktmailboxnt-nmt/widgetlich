package vn.widgetlich.lunar

/** Ngũ hành. */
enum class Element(val label: String) { KIM("Kim"), THUY("Thủy"), MOC("Mộc"), HOA("Hỏa"), THO("Thổ") }

/** Thông tin một tuổi (năm sinh âm lịch). */
data class Age(val year: Int) {
    val canIndex: Int get() = (year + 6) % 10
    val chiIndex: Int get() = (year + 8) % 12
    val name: String get() = CanChi.yearName(year)
    val animal: String get() = CanChi.zodiacAnimal(year)
    val napAm: String get() = Almanac.NAP_AM[((year - 4) % 60 + 60) % 60 / 2]
    val element: Element
        get() = when {
            napAm.endsWith("Kim") -> Element.KIM
            napAm.endsWith("Thủy") -> Element.THUY
            napAm.endsWith("Mộc") -> Element.MOC
            napAm.endsWith("Hỏa") -> Element.HOA
            else -> Element.THO
        }
}

data class CompatibilityResult(
    /** Điểm 0..10. */
    val score: Int,
    val verdict: String,
    /** Các dòng giải thích (dấu + là tốt, - là xấu). */
    val details: List<Pair<Int, String>>,
)

data class BuildCheck(
    val ageMu: Int,
    val kimLau: String?,
    val hoangOc: String,
    val hoangOcBad: Boolean,
    val tamTai: Boolean,
) {
    val isGood: Boolean get() = kimLau == null && !hoangOcBad && !tamTai
}

/** Xem tuổi hợp (vợ chồng, làm ăn) và xem tuổi làm nhà. */
object AgeCheck {
    private val GENERATES = mapOf(
        Element.KIM to Element.THUY, Element.THUY to Element.MOC, Element.MOC to Element.HOA,
        Element.HOA to Element.THO, Element.THO to Element.KIM,
    )
    private val CONTROLS = mapOf(
        Element.KIM to Element.MOC, Element.MOC to Element.THO, Element.THO to Element.THUY,
        Element.THUY to Element.HOA, Element.HOA to Element.KIM,
    )

    fun compatibility(a: Age, b: Age, business: Boolean = false): CompatibilityResult {
        val details = mutableListOf<Pair<Int, String>>()
        var score = 5

        // Mệnh (ngũ hành nạp âm)
        val ea = a.element
        val eb = b.element
        when {
            GENERATES[ea] == eb || GENERATES[eb] == ea -> {
                score += 2
                details += 2 to "Mệnh ${ea.label} và ${eb.label} tương sinh"
            }
            ea == eb -> {
                score += 1
                details += 1 to "Cùng mệnh ${ea.label}: bình hòa"
            }
            CONTROLS[ea] == eb || CONTROLS[eb] == ea -> {
                score -= 2
                details += -2 to "Mệnh ${ea.label} và ${eb.label} tương khắc"
            }
        }

        // Thiên can
        val canPair = "${CanChi.CAN[a.canIndex]} – ${CanChi.CAN[b.canIndex]}"
        when (kotlin.math.abs(a.canIndex - b.canIndex)) {
            5 -> {
                score += 1
                details += 1 to "Thiên can $canPair tương hợp"
            }
            6 -> {
                score -= 1
                details += -1 to "Thiên can $canPair xung khắc"
            }
            else -> details += 0 to "Thiên can $canPair bình thường"
        }

        // Địa chi
        val ca = a.chiIndex
        val cb = b.chiIndex
        val chiDiff = ((ca - cb) % 12 + 12) % 12
        val pair = "${CanChi.CHI[ca]} – ${CanChi.CHI[cb]}"
        when {
            (ca + cb) % 12 == 1 -> {
                score += 2
                details += 2 to "Địa chi $pair lục hợp"
            }
            chiDiff == 4 || chiDiff == 8 -> {
                score += 2
                details += 2 to "Địa chi $pair tam hợp"
            }
            chiDiff == 6 -> {
                score -= 2
                details += -2 to "Địa chi $pair lục xung"
            }
            (ca + cb) % 12 == 7 -> {
                score -= 1
                details += -1 to "Địa chi $pair lục hại"
            }
            (chiDiff == 3 || chiDiff == 9) && ca % 3 == cb % 3 -> {
                score -= 1
                details += -1 to "Địa chi $pair tứ hành xung"
            }
            chiDiff == 0 -> details += 0 to "Cùng tuổi ${CanChi.CHI[ca]}: bình hòa"
            else -> details += 0 to "Địa chi $pair không xung không hợp"
        }

        score = score.coerceIn(0, 10)
        val verdict = when {
            score >= 8 -> if (business) "Rất hợp tác làm ăn" else "Rất hợp, trăm năm hạnh phúc"
            score >= 6 -> if (business) "Hợp tác tốt" else "Khá hợp"
            score >= 4 -> "Trung bình, cần nhường nhịn"
            else -> if (business) "Khó hợp tác, nên cân nhắc" else "Không hợp lắm, cần hoá giải"
        }
        return CompatibilityResult(score, verdict, details)
    }

    private val KIM_LAU = mapOf(
        1 to "Kim Lâu Thân (hại bản thân)",
        3 to "Kim Lâu Thê (hại vợ/chồng)",
        6 to "Kim Lâu Tử (hại con cái)",
        8 to "Kim Lâu Lục súc (hại vật nuôi, tài sản)",
    )
    private val HOANG_OC = listOf("Nhất Cát", "Nhì Nghi", "Tam Địa Sát", "Tứ Tấn Tài", "Ngũ Thọ Tử", "Lục Hoang Ốc")
    private val HOANG_OC_BAD = setOf(2, 4, 5)

    /** Tuổi mụ (tuổi âm) của người sinh năm [birthYear] vào năm [year]. */
    fun ageMu(birthYear: Int, year: Int): Int = year - birthYear + 1

    fun kimLau(ageMu: Int): String? = KIM_LAU[ageMu % 9]

    fun hoangOcIndex(ageMu: Int): Int = ((ageMu / 10) - 1 + ageMu % 10).mod(6)

    /** Năm [year] có phạm Tam tai với tuổi [birthYear] không. */
    fun isTamTai(birthYear: Int, year: Int): Boolean {
        val birthChi = (birthYear + 8) % 12
        val yearChi = (year + 8) % 12
        // Nhóm tam hợp có chung (chi % 4); Tam tai rơi vào 3 năm bắt đầu từ chi xung với chi đầu nhóm.
        val start = when (birthChi % 4) {
            0 -> 2 // Thân Tý Thìn -> Dần Mão Thìn
            2 -> 8 // Dần Ngọ Tuất -> Thân Dậu Tuất
            1 -> 11 // Tỵ Dậu Sửu -> Hợi Tý Sửu
            else -> 5 // Hợi Mão Mùi -> Tỵ Ngọ Mùi
        }
        return (yearChi - start + 12) % 12 < 3
    }

    fun buildCheck(birthYear: Int, year: Int): BuildCheck {
        val mu = ageMu(birthYear, year)
        val ho = hoangOcIndex(mu)
        return BuildCheck(mu, kimLau(mu), HOANG_OC[ho], ho in HOANG_OC_BAD, isTamTai(birthYear, year))
    }
}
