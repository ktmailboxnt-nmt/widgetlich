package vn.widgetlich.app.desk

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.time.LocalDateTime
import kotlinx.coroutines.delay
import vn.widgetlich.app.data.SettingsRepository
import vn.widgetlich.app.data.WeatherRepository
import vn.widgetlich.app.data.toDayInfo
import vn.widgetlich.app.data.weatherIcon
import vn.widgetlich.app.ui.components.MoonIcon
import vn.widgetlich.app.ui.components.SkyBackground
import vn.widgetlich.app.ui.components.currentHour
import vn.widgetlich.lunar.LunarCalendar

/**
 * Lịch để bàn: đồng hồ to trên nền bầu trời theo giờ, ngày dương, ngày âm,
 * trăng, thời tiết và lời hay. Nội dung dịch chuyển nhẹ mỗi phút để tránh lưu ảnh màn hình.
 */
@Composable
fun DeskClockContent(animate: Boolean, onTap: (() -> Unit)? = null) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1_000L - System.currentTimeMillis() % 1_000L)
        }
    }
    val info = remember(now.toLocalDate()) { now.toLocalDate().toDayInfo() }
    val weather = remember(now.toLocalDate(), now.hour) { WeatherRepository.get(context).weather.value }
    val landscape = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp

    // Dịch chuyển nhỏ theo phút (chống lưu ảnh trên màn OLED).
    val shiftX by animateFloatAsState(((now.minute * 37) % 41 - 20).toFloat(), tween(2_000), label = "sx")
    val shiftY by animateFloatAsState(((now.minute * 53) % 31 - 15).toFloat(), tween(2_000), label = "sy")

    Box(
        Modifier
            .fillMaxSize()
            .then(
                if (onTap != null) {
                    Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onTap() }
                } else {
                    Modifier
                },
            ),
    ) {
        SkyBackground(currentHour(), Modifier.fillMaxSize(), animate)
        Column(
            Modifier
                .fillMaxSize()
                .padding(32.dp)
                .graphicsLayer {
                    translationX = shiftX * density
                    translationY = shiftY * density
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                "%02d:%02d".format(now.hour, now.minute),
                color = Color.White,
                fontSize = if (landscape) 120.sp else 96.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "${info.dayOfWeekName}, ${info.solar.day} tháng ${info.solar.month}, ${info.solar.year}",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Row(
                Modifier.padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MoonIcon(LunarCalendar.moonAge(info.jd), 40.dp, animate = animate)
                Column {
                    Text(
                        "${info.lunarLongText}",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Ngày ${info.dayCanChi} · Năm ${info.yearCanChi}",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 16.sp,
                    )
                }
                if (weather != null) {
                    Text(
                        "${weatherIcon(weather.currentCode)} ${"%.0f".format(weather.currentTemp)}°",
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            info.holidays.firstOrNull()?.let {
                Text("🎉 ${it.name}", color = Color(0xFFFFE082), fontSize = 18.sp, modifier = Modifier.padding(top = 10.dp))
            }
            Text(
                "“${info.proverb}”",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 15.sp,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 18.dp),
            )
        }
    }
}

/** Màn hình lịch để bàn toàn màn hình, giữ màn hình luôn sáng. */
class DeskClockActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        val animate = SettingsRepository.get(this).settings.value.animations
        setContent { DeskClockContent(animate = animate, onTap = { finish() }) }
    }
}
