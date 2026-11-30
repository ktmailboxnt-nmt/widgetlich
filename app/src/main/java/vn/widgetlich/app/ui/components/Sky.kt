package vn.widgetlich.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

private data class SkyKey(val hour: Float, val top: Color, val bottom: Color)

private val SKY = listOf(
    SkyKey(0f, Color(0xFF0B1026), Color(0xFF1B2A4A)),
    SkyKey(4.5f, Color(0xFF141E3C), Color(0xFF3B3366)),
    SkyKey(6f, Color(0xFFFF8A7A), Color(0xFFFFD3A5)),
    SkyKey(8f, Color(0xFF3F9BF0), Color(0xFF8FD3FE)),
    SkyKey(15.5f, Color(0xFF2F80ED), Color(0xFF56CCF2)),
    SkyKey(17.5f, Color(0xFFFF5F6D), Color(0xFFFFC371)),
    SkyKey(18.7f, Color(0xFF3A1C71), Color(0xFFD76D77)),
    SkyKey(20f, Color(0xFF0B1026), Color(0xFF1B2A4A)),
    SkyKey(24f, Color(0xFF0B1026), Color(0xFF1B2A4A)),
)

/** Màu trời (trên, dưới) theo giờ trong ngày (0..24). */
fun skyColors(hour: Float): Pair<Color, Color> {
    val h = ((hour % 24f) + 24f) % 24f
    val i = SKY.indexOfLast { it.hour <= h }.coerceIn(0, SKY.size - 2)
    val a = SKY[i]
    val b = SKY[i + 1]
    val f = ((h - a.hour) / (b.hour - a.hour)).coerceIn(0f, 1f)
    return lerp(a.top, b.top, f) to lerp(a.bottom, b.bottom, f)
}

fun currentHour(): Float = LocalTime.now().let { it.hour + it.minute / 60f }

/** Giờ hiện tại (cập nhật mỗi phút). */
@Composable
fun rememberCurrentHour(): Float {
    var hour by remember { mutableFloatStateOf(currentHour()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            hour = currentHour()
        }
    }
    return hour
}

private data class Star(val x: Float, val y: Float, val r: Float, val phase: Float)

/**
 * Bầu trời đổi theo giờ thật: bình minh, ban ngày (mặt trời, mây trôi),
 * hoàng hôn, ban đêm (sao lấp lánh). Dùng làm nền thẻ hôm nay và lịch để bàn.
 */
@Composable
fun SkyBackground(hour: Float, modifier: Modifier = Modifier, animate: Boolean = true) {
    val stars = remember {
        val rnd = Random(2026)
        List(40) { Star(rnd.nextFloat(), rnd.nextFloat() * 0.85f, 0.6f + rnd.nextFloat() * 1.4f, rnd.nextFloat()) }
    }
    val t = if (animate) {
        val transition = rememberInfiniteTransition(label = "sky")
        transition.animateFloat(
            0f,
            1f,
            infiniteRepeatable(tween(30_000, easing = LinearEasing), RepeatMode.Restart),
            label = "t",
        ).value
    } else {
        0.3f
    }
    val (top, bottom) = skyColors(hour)
    val isDay = hour in 6f..18.3f
    val nightness = when {
        hour < 5f || hour > 20f -> 1f
        hour in 5f..6.2f -> 1f - (hour - 5f) / 1.2f
        hour in 18.3f..20f -> (hour - 18.3f) / 1.7f
        else -> 0f
    }.coerceIn(0f, 1f)

    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(top, bottom)))
        val w = size.width
        val h = size.height

        // Sao
        if (nightness > 0f) {
            stars.forEach { s ->
                val tw = 0.4f + 0.6f * abs(sin((t * 8f + s.phase) * PI.toFloat()))
                drawCircle(Color.White.copy(alpha = nightness * tw), s.r * density, Offset(s.x * w, s.y * h))
            }
            // Trăng
            val moonC = Offset(w * 0.82f, h * 0.24f)
            drawCircle(Color(0xFFFFF8E1).copy(alpha = 0.18f * nightness), h * 0.16f, moonC)
            drawCircle(Color(0xFFFFF8E1).copy(alpha = nightness), h * 0.09f, moonC)
            drawCircle(top.copy(alpha = nightness), h * 0.085f, Offset(moonC.x + h * 0.04f, moonC.y - h * 0.02f))
        }

        // Mặt trời theo cung từ 6h đến 18h
        if (isDay) {
            val p = ((hour - 6f) / 12f).coerceIn(0f, 1f)
            val sun = Offset(w * (0.08f + 0.84f * p), h * (0.9f - sin(PI * p).toFloat() * 0.65f))
            val r = h * 0.1f
            drawCircle(Color(0xFFFFF59D).copy(alpha = 0.22f), r * 2.4f, sun)
            drawCircle(Color(0xFFFFF59D).copy(alpha = 0.35f), r * 1.6f, sun)
            rotate(t * 360f, sun) {
                for (k in 0 until 12) {
                    val a = k * PI / 6
                    drawLine(
                        Color(0xFFFFF9C4).copy(alpha = 0.55f),
                        Offset(sun.x + cos(a).toFloat() * r * 1.3f, sun.y + sin(a).toFloat() * r * 1.3f),
                        Offset(sun.x + cos(a).toFloat() * r * 1.9f, sun.y + sin(a).toFloat() * r * 1.9f),
                        strokeWidth = 2.5f * density,
                    )
                }
            }
            drawCircle(Color(0xFFFFFDE7), r, sun)

            // Mây trôi
            for (i in 0 until 3) {
                val cx = ((t * (0.6f + i * 0.25f) + i * 0.37f) % 1.3f - 0.15f) * w
                val cy = h * (0.2f + i * 0.22f)
                val cw = w * (0.18f + i * 0.04f)
                val cloud = Color.White.copy(alpha = 0.45f - i * 0.08f)
                drawOval(cloud, Offset(cx - cw / 2, cy - cw * 0.18f), Size(cw, cw * 0.36f))
                drawOval(cloud, Offset(cx - cw * 0.25f, cy - cw * 0.34f), Size(cw * 0.5f, cw * 0.4f))
            }
        }
        // Lớp tối nhẹ giúp chữ trắng dễ đọc
        drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.05f), Color.Black.copy(alpha = 0.25f))))
    }
}
