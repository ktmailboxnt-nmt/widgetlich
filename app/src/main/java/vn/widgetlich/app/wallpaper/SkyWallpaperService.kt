package vn.widgetlich.app.wallpaper

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.compose.ui.graphics.toArgb
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import vn.widgetlich.app.data.SettingsRepository
import vn.widgetlich.app.data.toDayInfo
import vn.widgetlich.app.ui.components.Season
import vn.widgetlich.app.ui.components.currentHour
import vn.widgetlich.app.ui.components.seasonOf
import vn.widgetlich.app.ui.components.skyColors
import vn.widgetlich.lunar.DayInfo
import vn.widgetlich.lunar.LunarCalendar

/**
 * Hình nền động "Bầu trời": màu trời đổi theo giờ thật (bình minh, nắng, hoàng hôn, đêm sao),
 * mặt trời / trăng đúng pha, mây trôi, hoa đào rơi dịp Tết, kèm ngày dương và ngày âm.
 * Chỉ vẽ khi màn hình chính đang hiện để tiết kiệm pin.
 */
class SkyWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = SkyEngine()

    private inner class SkyEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private val frameDelay = 50L // ~20 hình/giây
        private val startTime = SystemClock.elapsedRealtime()

        private val stars = Random(2026).let { rnd ->
            List(90) { floatArrayOf(rnd.nextFloat(), rnd.nextFloat() * 0.75f, 0.8f + rnd.nextFloat() * 1.6f, rnd.nextFloat()) }
        }
        private val petals = Random(7).let { rnd ->
            List(26) { floatArrayOf(rnd.nextFloat(), rnd.nextFloat(), 0.6f + rnd.nextFloat() * 0.8f, rnd.nextFloat()) }
        }

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            setShadowLayer(8f, 0f, 3f, 0x66000000)
        }

        private var cachedDate: LocalDate? = null
        private var info: DayInfo? = null

        private val drawRunner = Runnable { drawFrame() }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) drawFrame() else handler.removeCallbacks(drawRunner)
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            visible = false
            handler.removeCallbacks(drawRunner)
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            drawFrame()
        }

        override fun onDestroy() {
            handler.removeCallbacks(drawRunner)
            super.onDestroy()
        }

        private fun dayInfo(): DayInfo {
            val today = LocalDate.now()
            if (today != cachedDate || info == null) {
                cachedDate = today
                info = today.toDayInfo()
            }
            return info!!
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) render(canvas)
            } catch (e: Exception) {
            } finally {
                if (canvas != null) runCatching { holder.unlockCanvasAndPost(canvas) }
            }
            handler.removeCallbacks(drawRunner)
            if (visible) handler.postDelayed(drawRunner, frameDelay)
        }

        private fun render(c: Canvas) {
            val w = c.width.toFloat()
            val h = c.height.toFloat()
            val t = ((SystemClock.elapsedRealtime() - startTime) % 60_000L) / 60_000f // vòng 60 giây
            val hour = currentHour()
            val d = dayInfo()
            val settings = SettingsRepository.get(applicationContext).settings.value

            // Trời
            val (top, bottom) = skyColors(hour)
            paint.shader = LinearGradient(0f, 0f, 0f, h, top.toArgb(), bottom.toArgb(), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, h, paint)
            paint.shader = null

            val nightness = when {
                hour < 5f || hour > 20f -> 1f
                hour in 5f..6.2f -> 1f - (hour - 5f) / 1.2f
                hour in 18.3f..20f -> (hour - 18.3f) / 1.7f
                else -> 0f
            }.coerceIn(0f, 1f)

            // Sao
            if (nightness > 0f) {
                paint.color = android.graphics.Color.WHITE
                stars.forEach { s ->
                    val tw = 0.35f + 0.65f * abs(sin((t * 12f + s[3]) * PI.toFloat()))
                    paint.alpha = (255 * nightness * tw).toInt()
                    c.drawCircle(s[0] * w, s[1] * h, s[2] * 1.5f, paint)
                }
                paint.alpha = 255
                drawMoon(c, w * 0.78f, h * 0.16f, w * 0.07f, LunarCalendar.moonAge(d.jd), nightness)
            }

            // Mặt trời và mây
            if (hour in 6f..18.3f) {
                val p = ((hour - 6f) / 12f).coerceIn(0f, 1f)
                val sx = w * (0.1f + 0.8f * p)
                val sy = h * (0.55f - sin(PI * p).toFloat() * 0.42f)
                val r = w * 0.08f
                paint.color = 0xFFFFF59D.toInt()
                paint.alpha = 50
                c.drawCircle(sx, sy, r * 2.6f, paint)
                paint.alpha = 90
                c.drawCircle(sx, sy, r * 1.7f, paint)
                paint.alpha = 255
                paint.color = 0xFFFFFDE7.toInt()
                c.drawCircle(sx, sy, r, paint)
                paint.color = android.graphics.Color.WHITE
                for (i in 0 until 4) {
                    val cx = ((t * (0.5f + i * 0.2f) + i * 0.29f) % 1.4f - 0.2f) * w
                    val cy = h * (0.12f + i * 0.09f)
                    val cw = w * (0.28f + (i % 2) * 0.08f)
                    paint.alpha = 110 - i * 15
                    c.drawOval(RectF(cx - cw / 2, cy - cw * 0.16f, cx + cw / 2, cy + cw * 0.16f), paint)
                    c.drawOval(RectF(cx - cw * 0.22f, cy - cw * 0.3f, cx + cw * 0.22f, cy + cw * 0.06f), paint)
                }
                paint.alpha = 255
            }

            // Hoa đào / mai rơi dịp Tết và mùa xuân
            val season = seasonOf(d.lunar)
            if (season == Season.TET || season == Season.SPRING) {
                petals.forEach { p ->
                    val prog = (t * 3f * p[2] + p[1]) % 1f
                    val x = p[0] * w + sin((prog * 4f + p[3] * 6f) * PI.toFloat()) * w * 0.04f
                    val y = prog * (h + 80f) - 40f
                    paint.color = if (p[3] < 0.6f) 0xFFFFC1D6.toInt() else 0xFFFFE082.toInt()
                    c.save()
                    c.rotate(prog * 720f * p[2], x, y)
                    c.drawOval(RectF(x - 14f, y - 8f, x + 14f, y + 8f), paint)
                    c.restore()
                }
            }

            // Lớp tối nhẹ phía dưới để biểu tượng ứng dụng dễ nhìn
            paint.shader = LinearGradient(0f, h * 0.5f, 0f, h, 0x00000000, 0x55000000, Shader.TileMode.CLAMP)
            c.drawRect(0f, h * 0.5f, w, h, paint)
            paint.shader = null

            // Ngày tháng
            if (settings.wallpaperShowDate) {
                val y0 = h * 0.30f
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textPaint.textSize = w * 0.075f
                c.drawText("${d.dayOfWeekName}, ${d.solar.day} tháng ${d.solar.month}", w / 2, y0, textPaint)
                textPaint.typeface = Typeface.DEFAULT
                textPaint.textSize = w * 0.05f
                c.drawText("🌙 ${d.lunarLongText} · ${d.yearCanChi}", w / 2, y0 + w * 0.075f, textPaint)
                d.holidays.firstOrNull()?.let {
                    textPaint.textSize = w * 0.045f
                    c.drawText("🎉 ${it.name}", w / 2, y0 + w * 0.14f, textPaint)
                }
            }
        }

        /** Vẽ trăng đúng pha: nửa đĩa sáng + nửa elip ranh giới. */
        private fun drawMoon(c: Canvas, cx: Float, cy: Float, r: Float, age: Double, alpha: Float) {
            val a = (255 * alpha).toInt()
            paint.color = 0xFFFFF8E1.toInt()
            paint.alpha = (a * 0.18f).toInt()
            c.drawCircle(cx, cy, r * 1.5f, paint)
            paint.color = android.graphics.Color.BLACK
            paint.alpha = (a * 0.3f).toInt()
            c.drawCircle(cx, cy, r, paint)
            val f = (age / 29.530588853).toFloat().coerceIn(0f, 1f)
            val k = cos(2 * PI * f).toFloat()
            val waxing = f < 0.5f
            val ew = r * abs(k)
            val crescent = k > 0
            val path = Path().apply {
                moveTo(cx, cy - r)
                arcTo(RectF(cx - r, cy - r, cx + r, cy + r), -90f, if (waxing) 180f else -180f, false)
                val throughRight = if (waxing) crescent else !crescent
                arcTo(RectF(cx - ew, cy - r, cx + ew, cy + r), 90f, if (throughRight) -180f else 180f, false)
                close()
            }
            paint.color = 0xFFFFF8E1.toInt()
            paint.alpha = a
            c.drawPath(path, paint)
            paint.alpha = 255
        }
    }
}
