package vn.widgetlich.app.ui.events

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import vn.widgetlich.app.data.EventType
import vn.widgetlich.app.data.UserEvent
import vn.widgetlich.app.data.toDayInfo
import vn.widgetlich.app.ui.components.Stepper

private val REMIND_OPTIONS = listOf(0 to "Đúng ngày", 1 to "Trước 1 ngày", 3 to "Trước 3 ngày", 7 to "Trước 1 tuần")

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddEventDialog(
    initialDate: LocalDate?,
    onDismiss: () -> Unit,
    onSave: (UserEvent) -> Unit,
) {
    val info = remember(initialDate) { (initialDate ?: LocalDate.now()).toDayInfo() }
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(EventType.GIO) }
    var isLunar by remember { mutableStateOf(true) }
    var day by remember { mutableIntStateOf(info.lunar.day) }
    var month by remember { mutableIntStateOf(info.lunar.month) }
    var remind by remember { mutableIntStateOf(1) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm sự kiện") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tên (vd: Giỗ ông nội)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EventType.entries.forEach {
                        FilterChip(
                            selected = type == it,
                            onClick = { type = it },
                            label = { Text("${it.emoji} ${it.label}") },
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isLunar,
                        onClick = {
                            isLunar = true
                            day = info.lunar.day
                            month = info.lunar.month
                        },
                        label = { Text("🌙 Âm lịch") },
                    )
                    FilterChip(
                        selected = !isLunar,
                        onClick = {
                            isLunar = false
                            day = info.solar.day
                            month = info.solar.month
                        },
                        label = { Text("☀️ Dương lịch") },
                    )
                }
                Stepper("Ngày", day, 1..(if (isLunar) 30 else 31), { day = it })
                Stepper("Tháng", month, 1..12, { month = it })
                Text("Nhắc nhở", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    REMIND_OPTIONS.forEach { (value, label) ->
                        FilterChip(
                            selected = remind == value,
                            onClick = { remind = value },
                            label = { Text(label) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    onSave(
                        UserEvent(
                            id = System.currentTimeMillis(),
                            title = title.trim(),
                            day = day,
                            month = month,
                            isLunar = isLunar,
                            type = type,
                            remindDaysBefore = remind,
                        ),
                    )
                },
            ) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Huỷ") } },
    )
}
