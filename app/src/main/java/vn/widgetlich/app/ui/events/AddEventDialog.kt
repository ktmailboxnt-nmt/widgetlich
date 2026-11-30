package vn.widgetlich.app.ui.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import vn.widgetlich.app.data.EventType
import vn.widgetlich.app.data.UserEvent
import vn.widgetlich.app.data.toDayInfo
import vn.widgetlich.app.ui.components.Stepper
import vn.widgetlich.lunar.LunarCalendar
import vn.widgetlich.lunar.RecurrenceRule
import vn.widgetlich.lunar.Repeat

private val REMIND_OPTIONS = listOf(0 to "Đúng ngày", 1 to "Trước 1 ngày", 3 to "Trước 3 ngày", 7 to "Trước 1 tuần")

/** Hộp thoại thêm mới hoặc sửa sự kiện. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddEventDialog(
    initialDate: LocalDate?,
    onDismiss: () -> Unit,
    onSave: (UserEvent) -> Unit,
    editing: UserEvent? = null,
    initialType: EventType = EventType.GIO,
    isDraft: Boolean = false,
) {
    val info = remember(initialDate) { (initialDate ?: LocalDate.now()).toDayInfo() }
    val rule0 = editing?.rule
    var title by remember { mutableStateOf(editing?.title ?: "") }
    var type by remember { mutableStateOf(editing?.type ?: initialType) }
    var isLunar by remember { mutableStateOf(rule0?.isLunar ?: true) }
    var repeat by remember { mutableStateOf(rule0?.repeat ?: Repeat.YEARLY) }
    var day by remember { mutableIntStateOf(rule0?.day ?: info.lunar.day) }
    var month by remember { mutableIntStateOf(rule0?.month ?: info.lunar.month) }
    var year by remember { mutableIntStateOf(rule0?.year?.takeIf { it > 0 } ?: info.lunar.year) }
    var leap by remember { mutableStateOf(rule0?.isLeap ?: false) }
    var remind by remember { mutableIntStateOf(editing?.remindDaysBefore ?: 1) }
    var hour by remember { mutableIntStateOf(editing?.remindHour ?: 7) }
    var minute by remember { mutableIntStateOf(editing?.remindMinute ?: 0) }
    var note by remember { mutableStateOf(editing?.note ?: "") }
    var relation by remember { mutableStateOf(editing?.relation ?: "") }
    var hasDeathYear by remember { mutableStateOf(editing?.deathYear != null) }
    var deathYear by remember { mutableIntStateOf(editing?.deathYear ?: (info.lunar.year - 1)) }

    fun setCalendar(lunar: Boolean) {
        isLunar = lunar
        if (lunar) {
            day = info.lunar.day; month = info.lunar.month; year = info.lunar.year
        } else {
            day = info.solar.day; month = info.solar.month; year = info.solar.year
        }
        leap = false
    }

    val leapMonth = remember(year, isLunar) { if (isLunar) LunarCalendar.leapMonthOfYear(year) else 0 }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null || isDraft) "Thêm sự kiện" else "Sửa sự kiện") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (type == EventType.GIO) "Tên (vd: Giỗ ông nội)" else "Tên sự kiện") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EventType.entries.forEach {
                        FilterChip(selected = type == it, onClick = { type = it }, label = { Text("${it.emoji} ${it.label}") })
                    }
                }
                HorizontalDivider()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = isLunar, onClick = { setCalendar(true) }, label = { Text("🌙 Âm lịch") })
                    FilterChip(selected = !isLunar, onClick = { setCalendar(false) }, label = { Text("☀️ Dương lịch") })
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Repeat.entries.forEach {
                        FilterChip(selected = repeat == it, onClick = { repeat = it }, label = { Text(it.label) })
                    }
                }
                Stepper("Ngày", day, 1..(if (isLunar) 30 else 31), { day = it })
                if (repeat != Repeat.MONTHLY) Stepper("Tháng", month, 1..12, { month = it })
                if (repeat == Repeat.ONCE) {
                    Stepper("Năm", year, 1900..2100, { year = it })
                    if (isLunar && leapMonth == month) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Tháng $month nhuận", Modifier.weight(1f))
                            Switch(checked = leap, onCheckedChange = { leap = it })
                        }
                    }
                }
                if (type == EventType.GIO) {
                    HorizontalDivider()
                    OutlinedTextField(
                        value = relation,
                        onValueChange = { relation = it },
                        label = { Text("Quan hệ (vd: Ông nội, Bà ngoại)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Biết năm mất (để tính giỗ lần thứ mấy)", Modifier.weight(1f))
                        Switch(checked = hasDeathYear, onCheckedChange = { hasDeathYear = it })
                    }
                    if (hasDeathYear) Stepper("Năm mất (âm)", deathYear, 1900..2100, { deathYear = it })
                }
                HorizontalDivider()
                Text("Nhắc nhở", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    REMIND_OPTIONS.forEach { (value, label) ->
                        FilterChip(selected = remind == value, onClick = { remind = value }, label = { Text(label) })
                    }
                }
                Stepper("Giờ nhắc", hour, 0..23, { hour = it })
                Stepper("Phút", minute, 0..55, { minute = it }, step = 5)
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Ghi chú (không bắt buộc)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    onSave(
                        UserEvent(
                            id = editing?.id ?: System.currentTimeMillis(),
                            title = title.trim(),
                            rule = RecurrenceRule(
                                day = day,
                                month = if (repeat == Repeat.MONTHLY) 1 else month,
                                isLunar = isLunar,
                                repeat = repeat,
                                year = if (repeat == Repeat.ONCE) year else 0,
                                isLeap = repeat == Repeat.ONCE && isLunar && leap && leapMonth == month,
                            ),
                            type = type,
                            remindDaysBefore = remind,
                            remindHour = hour,
                            remindMinute = minute,
                            note = note.trim(),
                            relation = if (type == EventType.GIO) relation.trim() else "",
                            deathYear = if (type == EventType.GIO && hasDeathYear) deathYear else null,
                        ),
                    )
                },
            ) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Huỷ") } },
    )
}
