package vn.widgetlich.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlinx.coroutines.launch
import vn.widgetlich.app.data.AppSettings
import vn.widgetlich.app.data.DarkMode
import vn.widgetlich.app.ui.components.SectionCard
import vn.widgetlich.app.ui.components.Stepper
import vn.widgetlich.app.ui.theme.Palette
import vn.widgetlich.app.ui.theme.supportsDynamicColor
import vn.widgetlich.app.widget.updateAllWidgets
import vn.widgetlich.lunar.CanChi

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(settings: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val change: ((AppSettings) -> AppSettings) -> Unit = { transform ->
        onChange(transform)
        scope.launch { updateAllWidgets(context) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Cài đặt", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        SectionCard(title = "Màu giao diện") {
            Text(
                "Áp dụng cho cả app và widget.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Palette.entries
                    .filter { it != Palette.DYNAMIC || supportsDynamicColor() }
                    .forEach { palette ->
                        PaletteSwatch(palette, selected = settings.palette == palette) {
                            change { it.copy(palette = palette) }
                        }
                    }
            }
        }

        SectionCard(title = "Chế độ sáng / tối") {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                DarkMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = settings.darkMode == mode,
                        onClick = { change { it.copy(darkMode = mode) } },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = DarkMode.entries.size),
                    ) { Text(mode.label) }
                }
            }
        }

        SectionCard(title = "Năm sinh của bạn") {
            val year = settings.birthYear
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (year == null) "Bật để cảnh báo ngày xung tuổi và lọc khi chọn ngày tốt"
                    else "Tuổi ${CanChi.yearName(year)} (con ${CanChi.zodiacAnimal(year).lowercase()})",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Switch(
                    checked = year != null,
                    onCheckedChange = { on -> change { it.copy(birthYear = if (on) 1990 else null) } },
                )
            }
            if (year != null) {
                Stepper("Năm", year, 1920..LocalDate.now().year, { y -> change { it.copy(birthYear = y) } })
                Stepper("Nhanh ±10", year, 1920..LocalDate.now().year, { y -> change { it.copy(birthYear = y) } }, step = 10)
                Text(
                    "Tính theo năm âm lịch: nếu sinh trước Tết thì chọn năm trước đó.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SectionCard(title = "Hiển thị") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Đánh dấu ngày tốt trên lịch", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Chấm xanh dưới các ngày tốt",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = settings.showGoodDays,
                    onCheckedChange = { on -> change { it.copy(showGoodDays = on) } },
                )
            }
        }

        SectionCard(title = "Widget màn hình chính") {
            Text(
                "Nhấn giữ màn hình chính → Tiện ích (Widgets) → Lịch Việt. Có 5 widget:\n" +
                    "• Lịch hôm nay (3×2)\n• Ngày gọn (2×2)\n• Lịch tuần (4×1)\n• Lịch tháng (4×4)\n• Đếm ngược sự kiện (2×2)",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        Text(
            "Lịch Việt · Lịch âm tính theo thuật toán thiên văn, múi giờ Việt Nam (UTC+7).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PaletteSwatch(palette: Palette, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(
                    if (palette == Palette.DYNAMIC) {
                        Brush.sweepGradient(listOf(Color(0xFFE53935), Color(0xFFFFB300), Color(0xFF43A047), Color(0xFF1E88E5), Color(0xFF8E24AA), Color(0xFFE53935)))
                    } else {
                        Brush.linearGradient(listOf(palette.gradientStart, palette.gradientEnd))
                    },
                )
                .border(if (selected) 3.dp else 0.dp, if (selected) cs.onSurface else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Text("✓", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Text(
            palette.label,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
