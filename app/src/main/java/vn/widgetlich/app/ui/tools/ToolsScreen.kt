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
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalContext
import vn.widgetlich.app.desk.DeskClockActivity
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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

private enum class Tool(val title: String, val emoji: String, val subtitle: String) {
    GOOD_DAY("Chọn ngày tốt", "✨", "Cưới hỏi, khai trương, xuất hành…"),
    CONVERT("Đổi âm – dương", "🔄", "Đổi ngày qua lại, có tháng nhuận"),
    COUPLE("Xem tuổi vợ chồng", "💑", "Mệnh, Can, Chi hợp hay khắc"),
    BUSINESS("Hợp tác làm ăn", "🤝", "Xem tuổi đối tác"),
    HOUSE("Tuổi làm nhà", "🏠", "Kim Lâu, Hoang Ốc, Tam Tai"),
    COMPASS("La bàn phong thủy", "🧭", "Hướng Hỷ thần, Tài thần hôm nay"),
    DESK("Lịch để bàn", "🕰️", "Đồng hồ to, bầu trời theo giờ"),
}

/** Tab "Tiện ích": danh sách công cụ xem ngày, xem tuổi, la bàn... */
@Composable
fun ToolsScreen(settings: AppSettings, onOpenDate: (LocalDate) -> Unit) {
    var current by rememberSaveable { mutableStateOf<Tool?>(null) }
    BackHandler(enabled = current != null) { current = null }
    val tool = current
    if (tool == null) {
        val context = LocalContext.current
        ToolMenu(onPick = {
            if (it == Tool.DESK) {
                context.startActivity(Intent(context, DeskClockActivity::class.java))
            } else {
                current = it
            }
        })
    } else {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { current = null }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                }
                Text("${tool.emoji} ${tool.title}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.weight(1f)) {
                when (tool) {
                    Tool.GOOD_DAY -> GoodDayFinder(settings, onOpenDate)
                    Tool.CONVERT -> ConverterScreen(onOpenInCalendar = onOpenDate)
                    Tool.COUPLE -> CompatibilityScreen(settings, business = false)
                    Tool.BUSINESS -> CompatibilityScreen(settings, business = true)
                    Tool.HOUSE -> HouseScreen(settings)
                    Tool.COMPASS -> CompassScreen()
                    Tool.DESK -> Unit
                }
            }
        }
    }
}

@Composable
private fun ToolMenu(onPick: (Tool) -> Unit) {
    val cs = MaterialTheme.colorScheme
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(2) }) {
            Text("Tiện ích", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        gridItems(Tool.entries) { tool ->
            Column(
                Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(cs.surfaceContainer)
                    .clickable { onPick(tool) }
                    .padding(16.dp)
                    .heightIn(min = 120.dp),
            ) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(AppColors.heroGradient),
                    contentAlignment = Alignment.Center,
                ) { Text(tool.emoji, fontSize = 24.sp) }
                Text(
                    tool.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Text(tool.subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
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
