package vn.widgetlich.app.ui.tools

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.sin
import vn.widgetlich.app.data.toDayInfo
import vn.widgetlich.app.ui.components.InfoRow
import vn.widgetlich.app.ui.components.SectionCard
import vn.widgetlich.app.ui.theme.AppColors
import vn.widgetlich.lunar.Almanac

private val DIRECTION_ANGLES = mapOf(
    "Chính Bắc" to 0f, "Đông Bắc" to 45f, "Chính Đông" to 90f, "Đông Nam" to 135f,
    "Chính Nam" to 180f, "Tây Nam" to 225f, "Chính Tây" to 270f, "Tây Bắc" to 315f,
)
private val LABELS = listOf("B", "ĐB", "Đ", "ĐN", "N", "TN", "T", "TB")

/** La bàn với hướng Hỷ thần (đỏ) và Tài thần (vàng) của hôm nay. */
@Composable
fun CompassScreen() {
    val context = LocalContext.current
    val info = remember { LocalDate.now().toDayInfo() }
    val hy = Almanac.hyThan(info.jd)
    val tai = Almanac.taiThan(info.jd)
    var azimuth by remember { mutableFloatStateOf(0f) }
    var target by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableFloatStateOf(1f) }

    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (sm == null || sensor == null) {
            hasSensor = 0f
            onDispose { }
        } else {
            val rotation = FloatArray(9)
            val orientation = FloatArray(3)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    SensorManager.getRotationMatrixFromVector(rotation, event.values)
                    SensorManager.getOrientation(rotation, orientation)
                    val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360) % 360).toFloat()
                    // Giữ góc liên tục để kim không quay ngược một vòng khi qua 0°/360°.
                    var diff = deg - (target % 360f)
                    if (diff > 180f) diff -= 360f
                    if (diff < -180f) diff += 360f
                    target += diff
                    azimuth = deg
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            onDispose { sm.unregisterListener(listener) }
        }
    }

    val dial by animateFloatAsState(-target, tween(200), label = "dial")
    val cs = MaterialTheme.colorScheme
    val hyColor = AppColors.holiday()
    val taiColor = AppColors.Gold
    val ringColor = cs.primary
    val textColor = cs.onSurface

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "Hướng ${"%.0f".format(azimuth)}°",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Canvas(Modifier.fillMaxWidth().aspectRatio(1f).padding(12.dp)) {
            val r = size.minDimension / 2f
            val c = center
            // Kim cố định chỉ hướng điện thoại
            val pointer = Path().apply {
                moveTo(c.x, c.y - r - 4f)
                lineTo(c.x - 14f, c.y - r + 24f)
                lineTo(c.x + 14f, c.y - r + 24f)
                close()
            }
            rotate(dial, c) {
                drawCircle(ringColor.copy(alpha = 0.08f), r, c)
                drawCircle(ringColor, r, c, style = Stroke(width = 6f))
                for (i in 0 until 72) {
                    val a = Math.toRadians(i * 5.0 - 90)
                    val inner = if (i % 9 == 0) r - 28f else r - 14f
                    drawLine(
                        textColor.copy(alpha = if (i % 9 == 0) 0.8f else 0.3f),
                        Offset(c.x + inner * cos(a).toFloat(), c.y + inner * sin(a).toFloat()),
                        Offset(c.x + (r - 4f) * cos(a).toFloat(), c.y + (r - 4f) * sin(a).toFloat()),
                        strokeWidth = if (i % 9 == 0) 4f else 2f,
                    )
                }
                // Hướng Hỷ thần và Tài thần
                listOf(hy to hyColor, tai to taiColor).forEach { (dir, color) ->
                    val deg = DIRECTION_ANGLES[dir] ?: return@forEach
                    val a = Math.toRadians(deg - 90.0)
                    drawLine(
                        color,
                        c,
                        Offset(c.x + (r - 40f) * cos(a).toFloat(), c.y + (r - 40f) * sin(a).toFloat()),
                        strokeWidth = 10f,
                    )
                    drawCircle(color, 14f, Offset(c.x + (r - 40f) * cos(a).toFloat(), c.y + (r - 40f) * sin(a).toFloat()))
                }
                val paint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.CENTER
                    textSize = r / 7f
                    isFakeBoldText = true
                }
                LABELS.forEachIndexed { i, label ->
                    val a = Math.toRadians(i * 45.0 - 90)
                    val tr = r - r / 4f
                    paint.color = (if (i == 0) hyColor else textColor).toArgb()
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        c.x + tr * cos(a).toFloat(),
                        c.y + tr * sin(a).toFloat() + paint.textSize / 3f,
                        paint,
                    )
                }
                drawCircle(textColor, 10f, c)
            }
            drawPath(pointer, ringColor)
        }
        if (hasSensor == 0f) {
            Text("Điện thoại không có cảm biến la bàn.", color = AppColors.holiday())
        } else {
            Text(
                "Đặt điện thoại nằm ngang. Nếu la bàn lệch, hãy xoay điện thoại theo hình số 8 để hiệu chỉnh.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
        }
        SectionCard(title = "Hôm nay · ${info.dayCanChi}") {
            InfoRow("🔴 Hỷ thần (may mắn)", hy, valueColor = hyColor)
            InfoRow("🟡 Tài thần (tài lộc)", tai, valueColor = taiColor)
            Text(
                "Xuất hành theo hướng Hỷ thần để gặp may, hướng Tài thần để cầu tài lộc.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
        }
    }
}
