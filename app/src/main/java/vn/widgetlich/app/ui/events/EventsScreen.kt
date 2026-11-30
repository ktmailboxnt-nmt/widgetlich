package vn.widgetlich.app.ui.events

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import vn.widgetlich.app.widget.updateAllWidgets
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import vn.widgetlich.app.data.EventRepository
import vn.widgetlich.app.data.EventType
import vn.widgetlich.app.work.DailyWorker
import vn.widgetlich.app.data.UserEvent
import vn.widgetlich.app.data.daysBetween
import vn.widgetlich.app.data.nextTet
import vn.widgetlich.app.data.relativeText
import vn.widgetlich.app.data.toDayInfo
import vn.widgetlich.app.data.upcomingHolidays
import vn.widgetlich.app.data.weekdayName
import vn.widgetlich.app.ui.theme.AppColors
import vn.widgetlich.lunar.CanChi
import vn.widgetlich.lunar.Holiday

@Composable
fun EventsScreen(
    repo: EventRepository,
    events: List<UserEvent>,
    onOpenDate: (LocalDate) -> Unit,
    onEdit: (UserEvent) -> Unit,
    onAddGio: () -> Unit,
    onQuickSave: (UserEvent) -> Unit,
    onQuickEdit: (UserEvent) -> Unit,
) {
    val today = remember { LocalDate.now() }
    val lunarReminder by repo.lunarReminder.collectAsState()
    val holidays = remember(today) { upcomingHolidays(today, 366).take(20) }
    val sorted = remember(events, today) {
        events.filter { it.type != EventType.GIO }
            .map { it to it.nextOccurrence(today) }
            .sortedWith(compareBy(nullsLast()) { it.second })
    }
    val family = remember(events, today) {
        events.filter { it.type == EventType.GIO }
            .map { it to it.nextOccurrence(today) }
            .sortedWith(compareBy(nullsLast()) { it.second })
    }
    var pendingDelete by remember { mutableStateOf<UserEvent?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { TetCountdown(today, onClick = onOpenDate) }
        item { QuickAddCard(onSave = onQuickSave, onEdit = onQuickEdit) }
        item {
            ToggleCard(
                title = "Nhắc mùng 1 và ngày Rằm",
                subtitle = "Thông báo buổi sáng để chuẩn bị thắp hương",
                checked = lunarReminder,
                onChange = repo::setLunarReminder,
            )
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { SectionTitle("🕯️ Ngày giỗ dòng họ") }
                TextButton(onClick = onAddGio) { Text("+ Thêm giỗ") }
            }
        }
        if (family.isEmpty()) {
            item {
                Text(
                    "Lưu ngày giỗ ông bà, tổ tiên theo âm lịch: app tự đổi sang dương lịch mỗi năm, " +
                        "tính giỗ lần thứ mấy và nhắc trước để chuẩn bị. Có thể chia sẻ cho cả nhà trong Cài đặt.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
        items(family, key = { "g" + it.first.id }) { (event, next) ->
            EventRow(event, next, today, onClick = { onEdit(event) }, onOpen = { next?.let(onOpenDate) }, onDelete = { pendingDelete = event })
        }
        item { SectionTitle("Sự kiện của bạn") }
        if (sorted.isEmpty()) {
            item {
                Text(
                    "Chưa có sự kiện nào. Bấm \"Thêm\" để lưu sinh nhật âm lịch, ngày cúng hằng tháng, lịch hẹn…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
        items(sorted, key = { it.first.id }) { (event, next) ->
            EventRow(event, next, today, onClick = { onEdit(event) }, onOpen = { next?.let(onOpenDate) }, onDelete = { pendingDelete = event })
        }
        item { SectionTitle("Ngày lễ sắp tới") }
        items(holidays) { (date, holiday) ->
            HolidayRow(date, holiday, today, onClick = { onOpenDate(date) })
        }
    }

    pendingDelete?.let { event ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Xoá sự kiện?") },
            text = { Text("\"${event.title}\" sẽ bị xoá và không còn nhắc nữa.") },
            confirmButton = {
                TextButton(onClick = {
                    repo.remove(event.id)
                    pendingDelete = null
                    DailyWorker.runNow(context)
                    scope.launch { updateAllWidgets(context) }
                }) { Text("Xoá") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Huỷ") } },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 12.dp, start = 4.dp),
    )
}

@Composable
private fun TetCountdown(today: LocalDate, onClick: (LocalDate) -> Unit) {
    val (tet, lunarYear) = remember(today) { nextTet(today) }
    val todayInfo = remember(today) { today.toDayInfo() }
    val days = daysBetween(today, tet)
    val inTet = todayInfo.lunar.month == 1 && todayInfo.lunar.day <= 3 && !todayInfo.lunar.isLeap
    val soft = Color.White.copy(alpha = 0.85f)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(AppColors.heroGradient)
            .clickable { onClick(tet) }
            .padding(22.dp),
    ) {
        if (inTet) {
            Text("🧧 Chúc mừng năm mới!", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(
                "Hôm nay là ${todayInfo.lunarLongText} năm ${todayInfo.yearCanChi}",
                color = soft,
            )
        } else {
            Text("Đếm ngược đến Tết ${CanChi.yearName(lunarYear)}", color = soft, style = MaterialTheme.typography.titleSmall)
            Row(verticalAlignment = Alignment.Bottom) {
                Text("$days", color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.Bold)
                Text(" ngày", color = Color.White, fontSize = 22.sp, modifier = Modifier.padding(bottom = 10.dp))
            }
            Text(
                "${tet.weekdayName()}, ${tet.dayOfMonth}/${tet.monthValue}/${tet.year} · Năm con ${CanChi.zodiacAnimal(lunarYear)}",
                color = soft,
            )
        }
    }
}

@Composable
private fun ToggleCard(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}

@Composable
private fun DateBadge(date: LocalDate, container: Color, content: Color) {
    Box(
        Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${date.dayOfMonth}", color = content, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 20.sp)
            Text("Th${date.monthValue}", color = content, fontSize = 11.sp, lineHeight = 13.sp)
        }
    }
}

@Composable
private fun EventRow(
    event: UserEvent,
    next: LocalDate?,
    today: LocalDate,
    onClick: () -> Unit,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (next != null) {
                Box(Modifier.clickable(onClick = onOpen)) { DateBadge(next, cs.secondaryContainer, cs.onSecondaryContainer) }
            } else {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(cs.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) { Text("✓", color = cs.onSurfaceVariant) }
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text("${event.type.emoji} ${event.title}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                val extra = buildString {
                    if (event.relation.isNotBlank()) append(event.relation).append(" · ")
                    append(event.dateLabel)
                }
                Text(extra, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                val status = when {
                    next == null -> "Đã qua"
                    else -> buildString {
                        append(relativeText(today, next))
                        event.anniversaryNumber(next)?.let { append(" · giỗ lần thứ ").append(it) }
                        append(" · nhắc ").append(event.timeLabel)
                    }
                }
                Text(status, style = MaterialTheme.typography.labelMedium, color = cs.primary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Xoá", tint = cs.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun HolidayRow(date: LocalDate, holiday: Holiday, today: LocalDate, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val info = remember(date) { date.toDayInfo() }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DateBadge(
            date,
            if (holiday.isDayOff) cs.primaryContainer else cs.surfaceContainerHigh,
            if (holiday.isDayOff) cs.onPrimaryContainer else cs.onSurface,
        )
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(holiday.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "${date.weekdayName()} · Âm ${info.lunarShort}${if (holiday.isDayOff) " · Nghỉ lễ" else ""}",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
        }
        Text(relativeText(today, date), style = MaterialTheme.typography.labelLarge, color = cs.primary)
    }
}
