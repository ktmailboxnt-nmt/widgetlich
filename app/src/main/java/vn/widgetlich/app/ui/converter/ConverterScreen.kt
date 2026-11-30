package vn.widgetlich.app.ui.converter

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import vn.widgetlich.app.data.relativeText
import vn.widgetlich.app.data.toDayInfo
import vn.widgetlich.app.data.toLocalDate
import vn.widgetlich.app.data.weekdayName
import vn.widgetlich.app.ui.components.InfoRow
import vn.widgetlich.app.ui.components.SectionCard
import vn.widgetlich.app.ui.components.Stepper
import vn.widgetlich.app.ui.theme.AppColors
import vn.widgetlich.lunar.DayInfo
import vn.widgetlich.lunar.LunarCalendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConverterScreen(onOpenInCalendar: (LocalDate) -> Unit) {
    val today = remember { LocalDate.now() }
    val todayLunar = remember { today.toDayInfo().lunar }

    var mode by rememberSaveable { mutableIntStateOf(0) } // 0: dương → âm, 1: âm → dương

    var sDay by rememberSaveable { mutableIntStateOf(today.dayOfMonth) }
    var sMonth by rememberSaveable { mutableIntStateOf(today.monthValue) }
    var sYear by rememberSaveable { mutableIntStateOf(today.year) }

    var lDay by rememberSaveable { mutableIntStateOf(todayLunar.day) }
    var lMonth by rememberSaveable { mutableIntStateOf(todayLunar.month) }
    var lYear by rememberSaveable { mutableIntStateOf(todayLunar.year) }
    var lLeap by rememberSaveable { mutableStateOf(todayLunar.isLeap) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Đổi ngày âm – dương", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("Dương → Âm", "Âm → Dương").forEachIndexed { index, label ->
                SegmentedButton(
                    selected = mode == index,
                    onClick = { mode = index },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                ) { Text(label) }
            }
        }

        val result: LocalDate?
        if (mode == 0) {
            val maxDay = YearMonth.of(sYear, sMonth).lengthOfMonth()
            SectionCard(title = "Ngày dương lịch") {
                Stepper("Ngày", sDay.coerceAtMost(maxDay), 1..maxDay, { sDay = it })
                Stepper("Tháng", sMonth, 1..12, { sMonth = it })
                Stepper("Năm", sYear, 1900..2100, { sYear = it })
            }
            result = LocalDate.of(sYear, sMonth, sDay.coerceAtMost(maxDay))
        } else {
            val leapMonth = remember(lYear) { LunarCalendar.leapMonthOfYear(lYear) }
            val leap = lLeap && leapMonth == lMonth
            SectionCard(title = "Ngày âm lịch") {
                Stepper("Ngày", lDay, 1..30, { lDay = it })
                Stepper("Tháng", lMonth, 1..12, { lMonth = it })
                Stepper("Năm", lYear, 1900..2100, { lYear = it })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Tháng nhuận", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (leapMonth == 0) "Năm ${lYear} không có tháng nhuận"
                            else "Năm ${lYear} nhuận tháng $leapMonth",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = leap,
                        onCheckedChange = { lLeap = it },
                        enabled = leapMonth == lMonth,
                    )
                }
            }
            result = LunarCalendar.lunarToSolar(lDay, lMonth, lYear, leap)?.toLocalDate()
        }

        if (result == null) {
            SectionCard {
                Text(
                    "Ngày này không tồn tại. Tháng ${lMonth} âm lịch năm ${lYear} có thể là tháng thiếu (chỉ 29 ngày).",
                    color = AppColors.holiday(),
                )
            }
        } else {
            ResultCard(result.toDayInfo(), result, today, showLunar = mode == 0, onOpen = { onOpenInCalendar(result) })
        }
    }
}

@Composable
private fun ResultCard(
    info: DayInfo,
    date: LocalDate,
    today: LocalDate,
    showLunar: Boolean,
    onOpen: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(AppColors.heroGradient)
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val soft = Color.White.copy(alpha = 0.85f)
        Text(if (showLunar) "Âm lịch" else "Dương lịch", color = soft, style = MaterialTheme.typography.titleSmall)
        Text(
            if (showLunar) {
                "${info.lunar.day}/${info.lunar.month}${if (info.lunar.isLeap) " (nhuận)" else ""}/${info.lunar.year}"
            } else {
                "${date.weekdayName()}, ${date.dayOfMonth}/${date.monthValue}/${date.year}"
            },
            color = Color.White,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            if (showLunar) "${info.lunarLongText} năm ${info.yearCanChi}" else relativeText(today, date),
            color = soft,
        )
    }
    SectionCard(title = "Chi tiết") {
        InfoRow("Dương lịch", "${date.weekdayName()}, ${date.dayOfMonth}/${date.monthValue}/${date.year}")
        InfoRow("Âm lịch", "${info.lunarShort}/${info.lunar.year}")
        InfoRow("Ngày", info.dayCanChi)
        InfoRow("Tháng", info.monthCanChi)
        InfoRow("Năm", "${info.yearCanChi} (${info.zodiacAnimal})")
        InfoRow("Khoảng cách", relativeText(today, date))
        Button(onClick = onOpen, modifier = Modifier.fillMaxWidth()) { Text("Xem trên lịch") }
    }
}
