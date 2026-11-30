package vn.widgetlich.app.ui.tet

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import vn.widgetlich.app.data.AppSettings
import vn.widgetlich.app.data.TetMode
import vn.widgetlich.app.ui.components.Season
import vn.widgetlich.app.ui.components.seasonOf
import vn.widgetlich.lunar.CanChi
import vn.widgetlich.lunar.DayInfo

val TetRed = Color(0xFFC62828)
val TetGold = Color(0xFFFFD54F)
val TetGradient = Brush.linearGradient(listOf(Color(0xFFB71C1C), Color(0xFFD84315), Color(0xFFF9A825)))

/** Chủ đề Tết có đang bật không (tự động từ 23 tháng Chạp đến Rằm tháng Giêng). */
fun isTetActive(settings: AppSettings, today: DayInfo): Boolean = when (settings.tetMode) {
    TetMode.ON -> true
    TetMode.OFF -> false
    TetMode.AUTO -> seasonOf(today.lunar) == Season.TET
}

private val COUPLETS = listOf(
    "Thịt mỡ, dưa hành, câu đối đỏ" to "Cây nêu, tràng pháo, bánh chưng xanh",
    "Phúc lộc đầy nhà xuân phú quý" to "An khang thịnh vượng Tết vinh hoa",
    "Xuân sang cội phúc sinh nhành lộc" to "Tết đến cây nhân trổ quả an",
    "Năm mới bình an, muôn sự đến" to "Xuân về hạnh phúc, vạn điều vui",
    "Tân niên hạnh phúc bình an đến" to "Xuân nhật vinh hoa phú quý về",
)

private val BLESSINGS = listOf(
    "🧧 An khang thịnh vượng — cả năm sung túc, nhà cửa ấm êm.",
    "💰 Tấn tài tấn lộc — tiền vào như nước, làm ăn phát đạt.",
    "🌸 Vạn sự như ý — mong gì được nấy, nghĩ gì cũng thành.",
    "💪 Sức khoẻ dồi dào — ăn ngon ngủ kỹ, chẳng lo ốm đau.",
    "📚 Học hành tấn tới — thi đâu đỗ đó, học một hiểu mười.",
    "❤️ Tình duyên viên mãn — gia đình hạnh phúc, yêu thương đong đầy.",
    "🏠 Gia đạo bình an — trên thuận dưới hoà, con cháu sum vầy.",
    "🚀 Sự nghiệp thăng tiến — công việc hanh thông, quý nhân phù trợ.",
    "🍀 Lộc đầy cành — may mắn theo chân suốt mười hai tháng.",
    "😄 Tiếu khẩu thường khai — cười nhiều, vui nhiều, trẻ mãi không già.",
)

/** Bao lì xì đỏ rơi. */
@Composable
fun LixiRain(modifier: Modifier = Modifier, count: Int = 12) {
    val items = remember {
        val rnd = Random(88)
        List(count) { listOf(rnd.nextFloat(), rnd.nextFloat(), 0.6f + rnd.nextFloat() * 0.8f, rnd.nextFloat()) }
    }
    val transition = rememberInfiniteTransition(label = "lixi")
    val t by transition.animateFloat(
        0f,
        1f,
        infiniteRepeatable(tween(9_000, easing = LinearEasing), RepeatMode.Restart),
        label = "t",
    )
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        items.forEach { (x, phase, speed, kind) ->
            val p = (t * speed + phase) % 1f
            val y = p * (h + 60f) - 30f
            val cx = x * w + sin((p * 3f + phase * 5f) * PI.toFloat()) * 14.dp.toPx()
            val ew = 12.dp.toPx() * (0.8f + kind * 0.4f)
            val eh = ew * 1.4f
            rotate(sin((p * 4f + phase) * PI.toFloat()) * 25f, Offset(cx, y)) {
                if (kind < 0.7f) {
                    drawRoundRect(Color(0xFFE53935), Offset(cx - ew / 2, y - eh / 2), Size(ew, eh), CornerRadius(3.dp.toPx()))
                    drawRoundRect(TetGold, Offset(cx - ew / 2, y - eh / 2 + eh * 0.28f), Size(ew, eh * 0.12f))
                    drawCircle(TetGold, ew * 0.16f, Offset(cx, y + eh * 0.05f))
                } else {
                    drawCircle(Color(0xFFFFE082), ew * 0.35f, Offset(cx, y))
                }
            }
        }
    }
}

/** Băng rôn Tết: câu đối, hái lộc đầu năm và nhạc xuân. */
@Composable
fun TetBanner(today: DayInfo, animate: Boolean) {
    val couplet = remember(today.jd) { COUPLETS[today.jd % COUPLETS.size] }
    val playing by TetMusic.playing.collectAsState()
    var blessing by remember { mutableStateOf<String?>(null) }
    val year = if (today.lunar.month == 12) today.lunar.year + 1 else today.lunar.year

    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(TetGradient)
            .border(2.dp, TetGold.copy(alpha = 0.7f), RoundedCornerShape(24.dp)),
    ) {
        if (animate) LixiRain(Modifier.matchParentSize())
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                "🏮 Chúc Mừng Năm Mới ${CanChi.yearName(year)} 🏮",
                color = TetGold,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CoupletScroll(couplet.first, Modifier.weight(1f))
                CoupletScroll(couplet.second, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { blessing = BLESSINGS.random() },
                    colors = ButtonDefaults.buttonColors(containerColor = TetGold, contentColor = Color(0xFF7F0000)),
                ) { Text("🌸 Hái lộc đầu năm") }
                OutlinedButton(
                    onClick = { TetMusic.toggle() },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                ) { Text(if (playing) "⏸ Tắt nhạc" else "🎵 Nhạc xuân") }
            }
        }
    }

    blessing?.let { text ->
        AlertDialog(
            onDismissRequest = { blessing = null },
            title = { Text("🎋 Lộc đầu năm của bạn") },
            text = { Text(text, fontSize = 18.sp) },
            confirmButton = { TextButton(onClick = { blessing = BLESSINGS.random() }) { Text("Hái tiếp") } },
            dismissButton = { TextButton(onClick = { blessing = null }) { Text("Đóng") } },
        )
    }
}

@Composable
private fun CoupletScroll(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF9A0007).copy(alpha = 0.75f))
            .border(1.dp, TetGold, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = TetGold,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            fontSize = 14.sp,
        )
    }
}
