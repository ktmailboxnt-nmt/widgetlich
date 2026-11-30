package vn.widgetlich.lunar

import java.text.Normalizer

/** Kết quả phân tích một câu tiếng Việt mô tả sự kiện. */
data class ParsedEvent(
    val title: String,
    /** Mã loại: GIO, BIRTHDAY, ANNIVERSARY, WORSHIP, WORK, OTHER. */
    val kind: String,
    /** null nếu không tìm thấy ngày. */
    val rule: RecurrenceRule?,
    val hour: Int?,
    val minute: Int?,
    val remindDaysBefore: Int?,
)

/**
 * Hiểu câu tiếng Việt (có hoặc không dấu) để tạo sự kiện nhanh, ví dụ:
 * - "Giỗ ông nội 10/3 âm, nhắc trước 3 ngày"
 * - "Sinh nhật mẹ mùng 5 tháng chạp"
 * - "Cúng rằm hằng tháng 18h"
 * - "Họp phụ huynh 8h sáng thứ 6"
 * - "Đi khám răng ngày mai 14h30"
 * - "Kỷ niệm ngày cưới 20/10"
 */
object QuickParser {
    /** Bỏ dấu tiếng Việt, giữ nguyên độ dài chuỗi để vị trí khớp với chuỗi gốc. */
    fun fold(text: String): String = buildString(text.length) {
        for (c in text.lowercase()) {
            val base = when (c) {
                'đ' -> 'd'
                else -> Normalizer.normalize(c.toString(), Normalizer.Form.NFD).firstOrNull() ?: c
            }
            append(base)
        }
    }

    private val MONTH_WORDS = mapOf(
        "gieng" to 1, "hai" to 2, "ba" to 3, "tu" to 4, "bon" to 4, "nam" to 5, "sau" to 6,
        "bay" to 7, "tam" to 8, "chin" to 9, "muoi" to 10, "muoi mot" to 11, "muoi hai" to 12, "chap" to 12,
    )
    private const val MONTH_ALT = "\\d{1,2}|gieng|chap|muoi mot|muoi hai|muoi|mot|hai|ba|tu|bon|nam|sau|bay|tam|chin"

    private val RE_LUNAR = Regex("\\b(am lich|al|am)\\b")
    private val RE_SOLAR = Regex("\\b(duong lich|dl|duong)\\b")
    private val RE_RAM = Regex("\\bram(?:\\s+thang\\s+($MONTH_ALT))?\\b")
    private val RE_DAY_MONTH = Regex(
        "\\b(?:ngay|mung|mong)\\s+(\\d{1,2})(?:\\s+thang\\s+($MONTH_ALT))?(?:\\s+nam\\s+(\\d{4}))?\\b",
    )
    private val RE_NUM_DATE = Regex("(?<![\\d:])(\\d{1,2})\\s*[/\\-.]\\s*(\\d{1,2})(?:\\s*[/\\-.]\\s*(\\d{4}|\\d{2}))?(?![\\d:])")
    private val RE_TIME = Regex("\\b(\\d{1,2})\\s*(?:h|g|gio|:)\\s*(\\d{1,2})?(?:\\s*(?:p|phut))?(?:\\s+(sang|trua|chieu|toi|dem))?\\b")
    private val RE_PERIOD = Regex("\\b(sang|trua|chieu|toi|dem)\\b")
    private val RE_REMIND = Regex("\\bnhac(?:\\s+(?:toi|em|minh|anh))?\\s+truoc\\s+(\\d+)\\s*(ngay|tuan)\\b")
    private val RE_REPEAT = Regex("\\b(hang|moi)\\s+(nam|thang)\\b")
    private val RE_RELATIVE = Regex("\\b(hom nay|toi nay|sang nay|chieu nay|ngay mai|sang mai|chieu mai|toi mai|ngay kia|ngay mot)\\b")
    private val RE_WEEKDAY = Regex("\\b(?:(thu)\\s*(2|3|4|5|6|7|hai|ba|tu|nam|sau|bay)|(chu nhat|cn))(\\s+tuan\\s+(?:sau|toi))?\\b")

    private val WEEKDAY_WORDS = mapOf(
        "2" to 0, "hai" to 0, "3" to 1, "ba" to 1, "4" to 2, "tu" to 2,
        "5" to 3, "nam" to 3, "6" to 4, "sau" to 4, "7" to 5, "bay" to 5,
    )

    fun parse(text: String, todayJd: Int): ParsedEvent {
        val f = fold(text)
        val remove = mutableListOf<IntRange>()
        fun take(m: MatchResult) = remove.add(m.range)

        // Loại sự kiện
        val kind = when {
            Regex("\\bgio\\b").containsMatchIn(f) -> "GIO"
            f.contains("sinh nhat") || f.contains("thoi noi") || f.contains("day thang") -> "BIRTHDAY"
            f.contains("ky niem") || f.contains("ngay cuoi") -> "ANNIVERSARY"
            Regex("\\b(cung|ram|thap huong|le chua|di chua)\\b").containsMatchIn(f) -> "WORSHIP"
            Regex("\\b(hop|lam viec|deadline|hen|bao cao|phong van)\\b").containsMatchIn(f) -> "WORK"
            else -> "OTHER"
        }

        val lunarMark = RE_LUNAR.find(f)?.also(::take)
        val solarMark = RE_SOLAR.find(f)?.also(::take)

        var repeat: Repeat? = null
        RE_REPEAT.find(f)?.let {
            take(it)
            repeat = if (it.groupValues[2] == "nam") Repeat.YEARLY else Repeat.MONTHLY
        }

        var remind: Int? = null
        RE_REMIND.find(f)?.let {
            take(it)
            val n = it.groupValues[1].toIntOrNull() ?: 0
            remind = if (it.groupValues[2] == "tuan") n * 7 else n
        }

        // Giờ
        var hour: Int? = null
        var minute: Int? = null
        var period: String? = null
        RE_TIME.find(f)?.let {
            val h = it.groupValues[1].toInt()
            val m = it.groupValues[2].toIntOrNull() ?: 0
            if (h in 0..23 && m in 0..59) {
                take(it)
                hour = h
                minute = m
                period = it.groupValues[3].ifEmpty { null }
            }
        }

        // Ngày
        var day: Int? = null
        var month: Int? = null
        var year: Int? = null
        var lunarHint = false
        var absoluteJd: Int? = null

        val ram = RE_RAM.find(f)
        val dm = RE_DAY_MONTH.find(f)
        val num = RE_NUM_DATE.find(f)
        when {
            dm != null -> {
                take(dm)
                day = dm.groupValues[1].toInt()
                month = monthOf(dm.groupValues[2], lunarMark != null || kind == "GIO")
                year = dm.groupValues[3].toIntOrNull()
                if (f.substring(dm.range).startsWith("mung") || f.substring(dm.range).startsWith("mong")) lunarHint = true
            }
            num != null -> {
                take(num)
                day = num.groupValues[1].toInt()
                month = num.groupValues[2].toInt()
                year = num.groupValues[3].toIntOrNull()?.let { if (it < 100) 2000 + it else it }
            }
            ram != null -> {
                take(ram)
                day = 15
                month = monthOf(ram.groupValues[1], true)
                lunarHint = true
            }
        }

        if (day == null) {
            RE_RELATIVE.find(f)?.let {
                take(it)
                val w = it.groupValues[1]
                absoluteJd = todayJd + when {
                    w.endsWith("nay") -> 0
                    w.endsWith("mai") -> 1
                    else -> 2
                }
                if (period == null) {
                    period = when {
                        w.startsWith("sang") -> "sang"
                        w.startsWith("chieu") -> "chieu"
                        w.startsWith("toi") -> "toi"
                        else -> null
                    }
                }
            }
        }
        if (day == null && absoluteJd == null) {
            RE_WEEKDAY.find(f)?.let {
                take(it)
                val target = if (it.groupValues[3].isNotEmpty()) 6 else WEEKDAY_WORDS[it.groupValues[2]] ?: 0
                val todayDow = todayJd % 7 // 0 = Thứ Hai
                var diff = (target - todayDow + 7) % 7
                if (diff == 0) diff = 7
                if (it.groupValues[4].isNotEmpty() && diff < 7) diff += 7
                absoluteJd = todayJd + diff
            }
        }
        if (period == null) RE_PERIOD.find(f)?.let { period = it.groupValues[1] }
        hour?.let { h ->
            if ((period == "chieu" || period == "toi") && h < 12) hour = h + 12
            if (period == "dem" && h in 7..11) hour = h + 12
            if (period == "trua" && h < 5) hour = h + 12
        }
        // Bỏ chữ chỉ buổi nằm riêng (vd "8h sáng" đã bỏ cùng giờ; "sáng thứ 6" thì bỏ "sáng").
        RE_PERIOD.findAll(f).forEach { m -> if (remove.none { r -> m.range.first in r }) take(m) }

        // Âm hay dương lịch
        val isLunar = when {
            lunarMark != null -> true
            solarMark != null -> false
            lunarHint || kind == "GIO" || (kind == "WORSHIP" && absoluteJd == null) -> true
            else -> false
        }

        val rule: RecurrenceRule? = when {
            absoluteJd != null -> {
                val s = LunarCalendar.jdToDate(absoluteJd!!)
                RecurrenceRule(s.day, s.month, isLunar = false, repeat = Repeat.ONCE, year = s.year)
            }
            day != null && day!! in 1..31 -> {
                val d = day!!
                val r = repeat ?: when {
                    month == null -> Repeat.MONTHLY
                    year != null -> Repeat.ONCE
                    kind in setOf("GIO", "BIRTHDAY", "ANNIVERSARY") -> Repeat.YEARLY
                    isLunar -> Repeat.YEARLY
                    else -> Repeat.ONCE
                }
                val m = (month ?: 1).coerceIn(1, 12)
                if (r == Repeat.ONCE && year == null) {
                    // Chọn lần gần nhất sắp tới.
                    val today = DayInfo.ofJd(todayJd)
                    val baseYear = if (isLunar) today.lunar.year else today.solar.year
                    val y = listOf(baseYear, baseYear + 1).first {
                        val next = RecurrenceRule(d, m, isLunar, Repeat.ONCE, year = it).nextOccurrence(todayJd)
                        next != null
                    }
                    RecurrenceRule(d, m, isLunar, Repeat.ONCE, year = y)
                } else {
                    RecurrenceRule(d, m, isLunar, r, year = if (r == Repeat.ONCE) year!! else 0)
                }
            }
            repeat == Repeat.MONTHLY && kind == "WORSHIP" ->
                RecurrenceRule(if (Regex("\\bram\\b").containsMatchIn(f)) 15 else 1, 1, isLunar = true, repeat = Repeat.MONTHLY)
            else -> null
        }

        val title = cleanTitle(text, remove)
        return ParsedEvent(
            title = title.ifBlank { defaultTitle(kind) },
            kind = kind,
            rule = rule,
            hour = hour,
            minute = minute,
            remindDaysBefore = remind,
        )
    }

    private fun monthOf(word: String, lunar: Boolean): Int? {
        if (word.isEmpty()) return null
        word.toIntOrNull()?.let { return it }
        if (word == "mot") return if (lunar) 11 else 1
        return MONTH_WORDS[word]
    }

    private fun cleanTitle(original: String, remove: List<IntRange>): String {
        val keep = BooleanArray(original.length) { true }
        remove.forEach { r -> for (i in r) if (i in keep.indices) keep[i] = false }
        val sb = StringBuilder()
        original.forEachIndexed { i, c -> sb.append(if (keep[i]) c else ' ') }
        return sb.toString()
            .replace(Regex("\\s*[,;]\\s*(?=[,;]|$)"), "")
            .replace(Regex("\\s+"), " ")
            .replace(Regex("\\s+([,;.])"), "$1")
            .trim(' ', ',', ';', '.', '-', ':')
            .replace(Regex("\\b(vào|vao|lúc|luc|ngày|ngay)$", RegexOption.IGNORE_CASE), "")
            .trim(' ', ',', ';', '.', '-', ':')
            .replaceFirstChar { it.uppercase() }
    }

    private fun defaultTitle(kind: String) = when (kind) {
        "GIO" -> "Ngày giỗ"
        "BIRTHDAY" -> "Sinh nhật"
        "ANNIVERSARY" -> "Ngày kỷ niệm"
        "WORSHIP" -> "Cúng lễ"
        "WORK" -> "Công việc"
        else -> "Sự kiện"
    }
}
