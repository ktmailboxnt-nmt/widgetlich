package vn.widgetlich.app.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import vn.widgetlich.app.data.AppSettings
import vn.widgetlich.app.data.relativeText
import vn.widgetlich.app.data.toLocalDate
import vn.widgetlich.app.ui.converter.ConverterScreen
import vn.widgetlich.app.ui.theme.AppColors
import vn.widgetlich.lunar.Almanac
import vn.widgetlich.lunar.CanChi
import vn.widgetlich.lunar.DayInfo
import vn.widgetlich.lunar.Purpose

/** Tab "Xem ngày": chọn ngày tốt và đổi ngày âm dương. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsScreen(settings: AppSettings, onOpenDate: (LocalDate) -> Unit) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp),
        ) {
            listOf("Chọn ngày tốt", "Đổi âm – dương").forEachIndexed { index, label ->
                SegmentedButton(
                    selected = mode == index,
                    onClick = { mode = index },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                ) { Text(label) }
            }
        }
        Box(Modifier.weight(1f)) {
            if (mode == 0) {
                GoodDayFinder(settings, onOpenDate)
            } else {
                ConverterScreen(onOpenInCalendar = onOpenDate)
            }
        }
    }
}

private val RANGES = listOf(30 to "30 ngày", 90 to "3 tháng", 180 to "6 tháng", 365 to "1 năm")

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun GoodDayFinder(settings: AppSettings, onOpenDate: (LocalDate) -> Unit) {
    val today = remember { LocalDate.now() }
    var purpose by rememberSaveable { mutableStateOf(Purpose.WEDDING) }
    var range by rememberSaveable { mutableIntStateOf(90) }
    var useAge by rememberSaveable { mutableStateOf(true) }
    val birthYear = settings.birthYear?.takeIf { useAge }
    val startJd = remember(today) { (today.toEpochDay() + 2440588).toInt() }
    val results = remember(purpose, range, birthYear, startJd) {
        Almanac.findGoodDays(startJd, range, purpose, birthYear)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("Bạn định làm việc gì?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Purpose.entries.forEach {
                    FilterChip(
                        selected = purpose == it,
                        onClick = { purpose = it },
                        label = { Text("${it.emoji} ${it.label}") },
                    )
                }
            }
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RANGES.forEach { (days, label) ->
                    FilterChip(selected = range == days, onClick = { range = days }, label = { Text(label) })
                }
            }
        }
        if (settings.birthYear != null) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Tránh ngày xung tuổi ${CanChi.yearName(settings.birthYear)} (${settings.birthYear})",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(checked = useAge, onCheckedChange = { useAge = it })
                }
            }
        } else {
            item {
                Text(
                    "Mẹo: nhập năm sinh trong Cài đặt để loại các ngày xung tuổi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Text(
                "Tìm thấy ${results.size} ngày tốt",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        items(results, key = { it.jd }) { info ->
            GoodDayRow(info, today, onClick = { onOpenDate(info.solar.toLocalDate()) })
        }
        item {
            Text(
                "Ngày tốt = ngày hoàng đạo, trực hợp việc, không phạm Tam nương, Nguyệt kỵ, Dương công kỵ. " +
                    "Thông tin mang tính tham khảo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GoodDayRow(info: DayInfo, today: LocalDate, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val date = info.solar.toLocalDate()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cs.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(AppColors.heroGradient),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${date.dayOfMonth}", color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 20.sp)
                Text("Th${date.monthValue}", color = androidx.compose.ui.graphics.Color.White, fontSize = 11.sp, lineHeight = 13.sp)
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                "${info.dayOfWeekName}, ${date.dayOfMonth}/${date.monthValue}/${date.year}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "Âm ${info.lunarShort} · ${info.dayCanChi} · Trực ${info.truc.name}",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
        }
        Text(relativeText(today, date), style = MaterialTheme.typography.labelLarge, color = cs.primary)
    }
}
