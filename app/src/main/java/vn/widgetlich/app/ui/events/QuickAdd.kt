package vn.widgetlich.app.ui.events

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import vn.widgetlich.app.data.EventType
import vn.widgetlich.app.data.UserEvent
import vn.widgetlich.app.data.relativeText
import vn.widgetlich.app.data.weekdayName
import vn.widgetlich.app.ui.components.Pill
import vn.widgetlich.lunar.QuickParser

/** Chuyển câu đã phân tích thành sự kiện (null nếu chưa có ngày). */
fun parseToEvent(text: String, today: LocalDate): UserEvent? {
    val parsed = QuickParser.parse(text, (today.toEpochDay() + UserEvent.EPOCH_JD).toInt())
    val rule = parsed.rule ?: return null
    val type = runCatching { EventType.valueOf(parsed.kind) }.getOrDefault(EventType.OTHER)
    return UserEvent(
        id = System.currentTimeMillis(),
        title = parsed.title,
        rule = rule,
        type = type,
        remindDaysBefore = parsed.remindDaysBefore ?: if (type == EventType.GIO) 3 else 0,
        remindHour = parsed.hour ?: 7,
        remindMinute = parsed.minute ?: 0,
    )
}

private val EXAMPLES = listOf(
    "Giỗ ông nội 10/3 âm, nhắc trước 3 ngày",
    "Sinh nhật mẹ mùng 5 tháng giêng",
    "Họp phụ huynh 8h sáng thứ 6",
    "Cúng rằm hằng tháng 18h",
)

/** Ô "Gõ nhanh": gõ hoặc nói một câu, app tự hiểu ngày, giờ, âm/dương lịch và nhắc nhở. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickAddCard(onSave: (UserEvent) -> Unit, onEdit: (UserEvent) -> Unit) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    var text by rememberSaveable { mutableStateOf("") }
    val draft = remember(text) { if (text.isBlank()) null else parseToEvent(text, today) }

    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) text = spoken
        }
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("✍️ Thêm nhanh bằng một câu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("vd: Giỗ ông nội 10/3 âm, nhắc trước 3 ngày") },
                    modifier = Modifier.weight(1f),
                    maxLines = 3,
                )
                FilledTonalIconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
                            .putExtra(RecognizerIntent.EXTRA_PROMPT, "Nói sự kiện, ví dụ: giỗ bà ngoại mùng 5 tháng chạp")
                        runCatching { speech.launch(intent) }
                            .onFailure { Toast.makeText(context, "Máy chưa hỗ trợ nhập bằng giọng nói", Toast.LENGTH_SHORT).show() }
                    },
                    modifier = Modifier.padding(start = 8.dp),
                ) { Text("🎤", fontSize = 20.sp) }
            }

            if (text.isBlank()) {
                Text("Thử:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    EXAMPLES.forEach { ex ->
                        OutlinedButton(onClick = { text = ex }) { Text(ex, style = MaterialTheme.typography.labelMedium) }
                    }
                }
            } else if (draft == null) {
                Text(
                    "Chưa thấy ngày trong câu. Thêm ngày như \"10/3 âm\", \"mùng 5 tháng chạp\", \"thứ 6\", \"ngày mai\"…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                val next = draft.nextOccurrence(today)
                val cs = MaterialTheme.colorScheme
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill("${draft.type.emoji} ${draft.title}", cs.primaryContainer, cs.onPrimaryContainer)
                    Pill("📅 ${draft.dateLabel}", cs.secondaryContainer, cs.onSecondaryContainer)
                    Pill(
                        "🔔 " + (if (draft.remindDaysBefore > 0) "trước ${draft.remindDaysBefore} ngày, " else "") + draft.timeLabel,
                        cs.tertiaryContainer,
                        cs.onTertiaryContainer,
                    )
                    if (next != null) {
                        Pill(
                            "➡️ ${next.weekdayName()} ${next.dayOfMonth}/${next.monthValue}/${next.year} · ${relativeText(today, next)}",
                            cs.surfaceContainerHighest,
                            cs.onSurface,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        onSave(draft)
                        text = ""
                    }) { Text("Thêm") }
                    OutlinedButton(onClick = {
                        onEdit(draft)
                        text = ""
                    }) { Text("Chỉnh trước khi thêm") }
                }
            }
        }
    }
}
