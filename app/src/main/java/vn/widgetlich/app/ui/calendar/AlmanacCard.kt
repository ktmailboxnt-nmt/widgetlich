package vn.widgetlich.app.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.widgetlich.app.ui.components.InfoRow
import vn.widgetlich.app.ui.components.Pill
import vn.widgetlich.app.ui.components.SectionCard
import vn.widgetlich.app.ui.theme.AppColors
import vn.widgetlich.lunar.Almanac
import vn.widgetlich.lunar.CanChi
import vn.widgetlich.lunar.DayInfo
import vn.widgetlich.lunar.DayRating

/** Thẻ "Xem ngày tốt xấu" chi tiết. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlmanacCard(info: DayInfo, birthYear: Int?) {
    val cs = MaterialTheme.colorScheme
    val rating = remember(info) { info.rating }
    val truc = remember(info) { info.truc }
    val bad = remember(info) { info.badDayNames }
    val purposes = remember(info) { info.goodPurposes }
    val star = info.dayStar
    val good = AppColors.lucky()
    val warn = AppColors.holiday()
    val ratingColor = when (rating) {
        DayRating.GOOD -> good
        DayRating.NORMAL -> cs.tertiary
        DayRating.BAD -> warn
    }

    SectionCard(title = "Xem ngày tốt xấu") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Pill(
                when (rating) {
                    DayRating.GOOD -> "✨ ${rating.label}"
                    DayRating.NORMAL -> "⚖️ ${rating.label}"
                    DayRating.BAD -> "⚠️ ${rating.label}"
                },
                container = ratingColor.copy(alpha = 0.16f),
                content = ratingColor,
            )
            Text(
                "  ${star.name} · ${if (star.isLucky) "Hoàng đạo" else "Hắc đạo"}",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )
        }

        if (birthYear != null && Almanac.clashesWithBirthYear(info.jd, birthYear)) {
            Text(
                "⚠️ Ngày ${info.dayCanChi} xung với tuổi ${CanChi.yearName(birthYear)} của bạn, nên cân nhắc việc lớn.",
                color = warn,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        InfoRow("Trực", truc.name, valueColor = if (truc.score > 0) good else if (truc.score < 0) warn else Color.Unspecified)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("✅ Nên: ${truc.good}", style = MaterialTheme.typography.bodyMedium)
            Text("⛔ Kỵ: ${truc.bad}", style = MaterialTheme.typography.bodyMedium)
        }
        val mansion = info.mansion
        InfoRow(
            "Sao (Nhị thập bát tú)",
            "${mansion.fullName} · ${if (mansion.isGood) "tốt" else "xấu"}",
            valueColor = if (mansion.isGood) good else warn,
        )
        if (bad.isNotEmpty()) {
            InfoRow("Ngày kỵ", bad.joinToString(", "), valueColor = warn)
        }
        HorizontalDivider(color = cs.outlineVariant)
        InfoRow("Ngũ hành", info.napAm)
        InfoRow("Hỷ thần", Almanac.hyThan(info.jd))
        InfoRow("Tài thần", Almanac.taiThan(info.jd))
        InfoRow("Tuổi xung", info.clashChiName, valueColor = warn)
        InfoRow("Tuổi hợp", info.harmonyChiNames.joinToString(", "), valueColor = good)

        if (purposes.isNotEmpty()) {
            Text("Việc hợp làm hôm nay", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                purposes.forEach {
                    Pill("${it.emoji} ${it.label}", container = good.copy(alpha = 0.14f), content = good)
                }
            }
        }

        Text("Giờ hắc đạo (nên tránh)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            info.unluckyHours.forEach {
                Pill("${it.chi} (${it.range}h)", container = cs.surfaceContainerHighest, content = cs.onSurfaceVariant)
            }
        }
        Text(
            "Thông tin mang tính tham khảo theo quan niệm dân gian.",
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
