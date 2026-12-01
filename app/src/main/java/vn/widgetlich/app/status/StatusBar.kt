package vn.widgetlich.app.status

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import java.time.LocalDate
import vn.widgetlich.app.MainActivity
import vn.widgetlich.app.R
import vn.widgetlich.app.data.SettingsRepository
import vn.widgetlich.app.data.WeatherRepository
import vn.widgetlich.app.data.toDayInfo
import vn.widgetlich.app.data.weatherIcon

/** Vẽ ngày âm (vd "22") thành biểu tượng trắng để hiện trên thanh trạng thái. */
fun lunarDayBitmap(day: Int, month: Int, size: Int = 96): Bitmap {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    // Số ngày âm to ở trên, tháng âm nhỏ ở dưới.
    paint.textSize = size * 0.62f
    canvas.drawText("$day", size / 2f, size * 0.62f, paint)
    paint.textSize = size * 0.3f
    canvas.drawText("/$month", size / 2f, size * 0.96f, paint)
    return bmp
}

/**
 * Thông báo thường trực hiển thị ngày âm trên thanh trạng thái
 * (biểu tượng là số ngày âm, nội dung là thông tin ngày hôm nay).
 */
object StatusBarLunar {
    private const val CHANNEL_ID = "lunar_status"
    private const val NOTIFICATION_ID = 22_222

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(CHANNEL_ID, "Ngày âm trên thanh trạng thái", NotificationManager.IMPORTANCE_LOW).apply {
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        manager.createNotificationChannel(channel)
    }

    /** Cập nhật hoặc gỡ thông báo theo cài đặt. Gọi lúc mở app, nửa đêm và khi đổi cài đặt. */
    @SuppressLint("MissingPermission")
    fun update(context: Context) {
        val app = context.applicationContext
        val nm = NotificationManagerCompat.from(app)
        val enabled = SettingsRepository.get(app).settings.value.statusBarLunar
        if (!enabled) {
            nm.cancel(NOTIFICATION_ID)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel(app)
        val info = LocalDate.now().toDayInfo()
        val weather = WeatherRepository.get(app).weather.value
        val lunarMonth = (if (info.lunar.isLeap) "Nhuận " else "") + "tháng ${info.lunarMonthName}"
        val title = "$lunarMonth · Năm ${info.yearCanChi}"
        val line1 = buildString {
            append(info.dayOfWeekName).append(", ").append(info.solar.day).append('/').append(info.solar.month)
            if (weather != null) {
                append(" · ").append(weatherIcon(weather.currentCode)).append(' ')
                append("%.0f".format(weather.currentTemp)).append('°')
            }
        }
        val line2 = "Ngày ${info.dayCanChi} · ${info.rating.label}"
        val hours = "Giờ hoàng đạo: " + info.luckyHours.joinToString(", ") { "${it.chi} (${it.range})" }
        val extra = info.holidays.firstOrNull()?.let { "🎉 ${it.name}" } ?: "Trực ${info.truc.name} · Sao ${info.mansion.short}"

        fun fill(views: RemoteViews) {
            views.setTextViewText(R.id.n_lunar_day, "${info.lunar.day}")
            views.setTextViewText(R.id.n_lunar_month, "${info.lunar.month}${if (info.lunar.isLeap) "N" else ""} âm")
            views.setTextViewText(R.id.n_title, title)
            views.setTextViewText(R.id.n_line1, line1)
            views.setTextViewText(R.id.n_line2, line2)
        }
        val small = RemoteViews(app.packageName, R.layout.notif_lunar_small).also(::fill)
        val big = RemoteViews(app.packageName, R.layout.notif_lunar_big).also {
            fill(it)
            it.setTextViewText(R.id.n_hours, hours)
            it.setTextViewText(R.id.n_extra, extra)
        }

        val intent = PendingIntent.getActivity(
            app,
            2,
            Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(app, CHANNEL_ID)
            .setSmallIcon(IconCompat.createWithBitmap(lunarDayBitmap(info.lunar.day, info.lunar.month)))
            // Tiêu đề ngắn dùng khi máy không hỗ trợ bố cục riêng.
            .setContentTitle("${info.lunar.day}/${info.lunar.month} âm · ${info.dayCanChi}")
            .setContentText(line1)
            .setCustomContentView(small)
            .setCustomBigContentView(big)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setContentIntent(intent)
            .setOngoing(true)
            .setShowWhen(false)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        runCatching { nm.notify(NOTIFICATION_ID, notification) }
    }
}

/** Ô "Lịch âm" trong bảng cài đặt nhanh (kéo thanh thông báo xuống). */
class LunarTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        val info = LocalDate.now().toDayInfo()
        tile.label = "${info.lunar.day}/${info.lunar.month} âm"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = info.dayCanChi
        }
        tile.icon = Icon.createWithBitmap(lunarDayBitmap(info.lunar.day, info.lunar.month))
        tile.state = Tile.STATE_ACTIVE
        tile.updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(
                PendingIntent.getActivity(this, 3, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT),
            )
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
