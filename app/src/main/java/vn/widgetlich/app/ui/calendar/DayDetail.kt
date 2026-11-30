package vn.widgetlich.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import vn.widgetlich.app.data.UserEvent
import vn.widgetlich.app.data.relativeText
import vn.widgetlich.app.ui.components.InfoRow
import vn.widgetlich.app.ui.components.Pill
import vn.widgetlich.app.ui.components.SectionCard
import vn.widgetlich.app.ui.theme.AppColors
import vn.widgetlich.lunar.DayInfo

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayDetail(
    info: DayInfo,
    today: LocalDate,
    events: List<UserEvent>,
    birthYear: Int?,
    onAddEvent: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val date = LocalDate.of(info.solar.year, info.solar.month, info.solar.day)
    Column(
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HeroCard(info, relativeText(today, date))

        val holidays = info.holidays
        if (holidays.isNotEmpty() || events.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                holidays.forEach {
                    Pill(
                        "🎉 ${it.name}${if (it.isDayOff) " · nghỉ lễ" else ""}",
                        container = cs.primaryContainer,
                        content = cs.onPrimaryContainer,
                    )
                }
                events.forEach {
                    Pill(
                        "${it.type.emoji} ${it.title}",
                        container = cs.secondaryContainer,
                        content = cs.onSecondaryContainer,
                    )
                }
            }
        }

        SectionCard(title = "Lịch vạn niên") {
            val star = info.dayStar
            InfoRow("Ngày", info.dayCanChi)
            InfoRow("Tháng", info.monthCanChi)
            InfoRow("Năm", "${info.yearCanChi} (${info.zodiacAnimal})")
            InfoRow(
                "Trực nhật",
                "${star.name} · ${if (star.isLucky) "Hoàng đạo" else "Hắc đạo"}",
                valueColor = if (star.isLucky) AppColors.lucky() else AppColors.holiday(),
            )
            InfoRow("Tiết khí", info.solarTermStart?.let { "Bắt đầu $it" } ?: info.solarTerm)
            InfoRow("Mặt trăng", "${info.moonPhase.emoji} ${info.moonPhase.label}")
        }

        AlmanacCard(info, birthYear)

        SectionCard(title = "Giờ hoàng đạo") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                info.luckyHours.forEach {
                    Pill(
                        "${it.chi} (${it.range}h)",
                        container = cs.tertiaryContainer,
                        content = cs.onTertiaryContainer,
                    )
                }
            }
        }

        OutlinedButton(onClick = onAddEvent, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text("  Thêm nhắc nhở cho ngày này")
        }
    }
}

@Composable
private fun HeroCard(info: DayInfo, relative: String) {
    val white = Color.White
    val soft = Color.White.copy(alpha = 0.85f)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(AppColors.heroGradient)
            .padding(horizontal = 22.dp, vertical = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${info.dayOfWeekName} · $relative", color = soft, style = MaterialTheme.typography.titleSmall)
                Text(
                    "${info.solar.day}",
                    color = white,
                    fontSize = 64.sp,
                    lineHeight = 68.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text("Tháng ${info.solar.month}, ${info.solar.year}", color = soft, style = MaterialTheme.typography.titleMedium)
            }
            Box(
                Modifier
                    .padding(horizontal = 14.dp)
                    .width(1.dp)
                    .height(100.dp)
                    .background(white.copy(alpha = 0.35f)),
            )
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(info.moonPhase.emoji, fontSize = 26.sp)
                Text(
                    "${info.lunar.day}",
                    color = white,
                    fontSize = 44.sp,
                    lineHeight = 48.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text("Tháng ${info.lunarMonthName}", color = soft, style = MaterialTheme.typography.titleSmall)
                Text("Năm ${info.yearCanChi}", color = soft, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
