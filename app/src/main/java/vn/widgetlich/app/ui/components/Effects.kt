package vn.widgetlich.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import vn.widgetlich.lunar.LunarDate

/** Hiệu ứng theo mùa (theo tháng âm lịch). */
enum class Season { TET, SPRING, SUMMER, AUTUMN, WINTER }

fun seasonOf(lunar: LunarDate): Season = when {
    (lunar.month == 12 && lunar.day >= 23) || (lunar.month == 1 && lunar.day <= 15) -> Season.TET
    lunar.month in 1..3 -> Season.SPRING
    lunar.month in 4..6 -> Season.SUMMER
    lunar.month in 7..9 -> Season.AUTUMN
    else -> Season.WINTER
}

private data class Particle(val x: Float, val phase: Float, val speed: Float, val size: Float, val tint: Int)

/** Lớp hạt chuyển động: hoa đào/mai rơi (xuân, Tết), đom đóm (hạ), lá rơi (thu), tuyết (đông). */
@Composable
fun SeasonalParticles(season: Season, modifier: Modifier = Modifier, count: Int = 18) {
    val particles = remember(season, count) {
        val rnd = Random(season.ordinal * 31 + 7)
        List(count) {
            Particle(rnd.nextFloat(), rnd.nextFloat(), 0.6f + rnd.nextFloat() * 0.8f, 0.6f + rnd.nextFloat() * 0.8f, rnd.nextInt(3))
        }
    }
    val transition = rememberInfiniteTransition(label = "particles")
    val t by transition.animateFloat(
        0f,
        1f,
        infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Restart),
        label = "t",
    )
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        particles.forEach { p ->
            val progress = (t * p.speed + p.phase) % 1f
            val sway = sin((progress * 4f + p.phase * 6f) * PI.toFloat()) * 18.dp.toPx() * p.size
            when (season) {
                Season.TET, Season.SPRING -> {
                    val y = progress * (h + 40f) - 20f
                    val color = when (p.tint) {
                        0 -> Color(0xFFFFC1D6) // hoa đào
                        1 -> Color(0xFFFFE082) // hoa mai
                        else -> Color(0xFFFFF0F5)
                    }
                    petal(Offset(p.x * w + sway, y), 7.dp.toPx() * p.size, progress * 720f * p.speed, color)
                }
                Season.AUTUMN -> {
                    val y = progress * (h + 40f) - 20f
                    val color = when (p.tint) {
                        0 -> Color(0xFFFFB74D)
                        1 -> Color(0xFFE65100)
                        else -> Color(0xFFFFD180)
                    }
                    leaf(Offset(p.x * w + sway * 1.6f, y), 9.dp.toPx() * p.size, progress * 540f, color)
                }
                Season.WINTER -> {
                    val y = progress * (h + 20f) - 10f
                    drawCircle(Color.White.copy(alpha = 0.75f), 2.2.dp.toPx() * p.size, Offset(p.x * w + sway * 0.6f, y))
                }
                Season.SUMMER -> {
                    val y = h - progress * (h + 20f) + 10f
                    val twinkle = 0.35f + 0.65f * abs(sin((progress * 6f + p.phase) * PI.toFloat()))
                    val center = Offset(p.x * w + sway, y)
                    drawCircle(Color(0xFFFFF59D).copy(alpha = 0.25f * twinkle), 7.dp.toPx() * p.size, center)
                    drawCircle(Color(0xFFFFFDE7).copy(alpha = twinkle), 2.dp.toPx() * p.size, center)
                }
            }
        }
    }
}

private fun DrawScope.petal(center: Offset, r: Float, angle: Float, color: Color) {
    rotate(angle, center) {
        drawOval(color.copy(alpha = 0.9f), Offset(center.x - r, center.y - r * 0.55f), Size(r * 2, r * 1.1f))
    }
}

private fun DrawScope.leaf(center: Offset, r: Float, angle: Float, color: Color) {
    rotate(angle, center) {
        val path = Path().apply {
            moveTo(center.x - r, center.y)
            quadraticBezierTo(center.x, center.y - r * 0.9f, center.x + r, center.y)
            quadraticBezierTo(center.x, center.y + r * 0.9f, center.x - r, center.y)
            close()
        }
        drawPath(path, color.copy(alpha = 0.9f))
    }
}

/** Pháo hoa cho những ngày Tết. */
@Composable
fun Fireworks(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "fireworks")
    val t by transition.animateFloat(
        0f,
        1f,
        infiniteRepeatable(tween(4_000, easing = LinearEasing), RepeatMode.Restart),
        label = "t",
    )
    val colors = listOf(Color(0xFFFFD54F), Color(0xFFFF8A80), Color(0xFFFFFFFF), Color(0xFFFFAB40))
    Canvas(modifier) {
        for (i in 0 until 3) {
            val phase = (t * 1.5f + i / 3f) % 1f
            val cx = size.width * (0.2f + 0.3f * i)
            val cy = size.height * (0.25f + 0.15f * ((i * 7) % 3))
            val radius = phase * size.minDimension * 0.28f
            val alpha = (1f - phase).coerceIn(0f, 1f)
            val color = colors[i % colors.size]
            for (k in 0 until 12) {
                val a = k * (2 * PI / 12)
                val p = Offset(cx + radius * cos(a).toFloat(), cy + radius * sin(a).toFloat())
                drawCircle(color.copy(alpha = alpha), 2.5.dp.toPx() * (1.2f - phase * 0.6f), p)
            }
        }
    }
}

/** Mặt trăng vẽ đúng pha theo tuổi trăng (0..29.5 ngày). */
@Composable
fun MoonIcon(age: Double, size: Dp, modifier: Modifier = Modifier, animate: Boolean = true) {
    val transition = rememberInfiniteTransition(label = "moon")
    val glow by transition.animateFloat(
        0.15f,
        0.35f,
        infiniteRepeatable(tween(2_400), RepeatMode.Reverse),
        label = "glow",
    )
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2f * 0.8f
        val c = center
        val lit = Color(0xFFFFF8E1)
        val dark = Color(0xFF000000).copy(alpha = 0.28f)
        drawCircle(lit.copy(alpha = if (animate) glow else 0.2f), r * 1.22f, c)
        drawCircle(dark, r, c)
        val f = (age / 29.530588853).toFloat().coerceIn(0f, 1f)
        val k = cos(2 * PI * f).toFloat()
        val waxing = f < 0.5f
        val ew = r * abs(k)
        val circle = Rect(c.x - r, c.y - r, c.x + r, c.y + r)
        val ellipse = Rect(c.x - ew, c.y - r, c.x + ew, c.y + r)
        val crescent = k > 0
        // Phần sáng = nửa đĩa phía sáng + nửa elip ranh giới sáng tối.
        val litPath = Path().apply {
            moveTo(c.x, c.y - r)
            arcTo(circle, -90f, if (waxing) 180f else -180f, false)
            val throughRight = if (waxing) crescent else !crescent
            arcTo(ellipse, 90f, if (throughRight) -180f else 180f, false)
            close()
        }
        drawPath(litPath, lit)
    }
}
