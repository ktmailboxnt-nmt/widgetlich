package vn.widgetlich.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import vn.widgetlich.app.data.AppSettings
import vn.widgetlich.app.data.DarkMode

private val LightNeutral = Color(0xFFFDFBFA)
private val DarkNeutral = Color(0xFF151313)

private fun tint(color: Color, base: Color, amount: Float) = color.copy(alpha = amount).compositeOver(base)

private fun lightScheme(p: Palette): ColorScheme {
    val bg = tint(p.primary, LightNeutral, 0.03f)
    return lightColorScheme(
        primary = p.primary,
        onPrimary = Color.White,
        primaryContainer = p.primaryContainer,
        onPrimaryContainer = p.onPrimaryContainer,
        secondary = p.primary,
        onSecondary = Color.White,
        secondaryContainer = tint(p.primary, LightNeutral, 0.14f),
        onSecondaryContainer = p.onPrimaryContainer,
        tertiary = Color(0xFF8C5000),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFE3B3),
        onTertiaryContainer = Color(0xFF2B1700),
        background = bg,
        onBackground = Color(0xFF1D1B1B),
        surface = bg,
        onSurface = Color(0xFF1D1B1B),
        surfaceVariant = tint(p.primary, LightNeutral, 0.10f),
        onSurfaceVariant = Color(0xFF4F4545),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = tint(p.primary, LightNeutral, 0.05f),
        surfaceContainer = tint(p.primary, LightNeutral, 0.08f),
        surfaceContainerHigh = tint(p.primary, LightNeutral, 0.11f),
        surfaceContainerHighest = tint(p.primary, LightNeutral, 0.14f),
        outline = Color(0xFF817575),
        outlineVariant = Color(0xFFD3C8C7),
    )
}

private fun darkScheme(p: Palette): ColorScheme {
    val bg = tint(p.darkPrimary, DarkNeutral, 0.03f)
    return darkColorScheme(
        primary = p.darkPrimary,
        onPrimary = p.onPrimaryContainer,
        primaryContainer = p.darkPrimaryContainer,
        onPrimaryContainer = p.darkOnPrimaryContainer,
        secondary = p.darkPrimary,
        onSecondary = p.onPrimaryContainer,
        secondaryContainer = tint(p.darkPrimary, DarkNeutral, 0.20f),
        onSecondaryContainer = p.darkOnPrimaryContainer,
        tertiary = Color(0xFFFFB95C),
        onTertiary = Color(0xFF4A2800),
        tertiaryContainer = Color(0xFF5A3A00),
        onTertiaryContainer = Color(0xFFFFDDB3),
        background = bg,
        onBackground = Color(0xFFECE0DF),
        surface = bg,
        onSurface = Color(0xFFECE0DF),
        surfaceVariant = tint(p.darkPrimary, DarkNeutral, 0.14f),
        onSurfaceVariant = Color(0xFFD3C8C7),
        surfaceContainerLowest = Color(0xFF0F0E0E),
        surfaceContainerLow = tint(p.darkPrimary, DarkNeutral, 0.06f),
        surfaceContainer = tint(p.darkPrimary, DarkNeutral, 0.09f),
        surfaceContainerHigh = tint(p.darkPrimary, DarkNeutral, 0.12f),
        surfaceContainerHighest = tint(p.darkPrimary, DarkNeutral, 0.15f),
        outline = Color(0xFF9C8F8E),
        outlineVariant = Color(0xFF4F4545),
    )
}

private val LocalHeroGradient = staticCompositionLocalOf<Brush> {
    Brush.linearGradient(listOf(Palette.RED.gradientStart, Palette.RED.gradientEnd))
}

/** Màu riêng của ứng dụng (ngày lễ, sự kiện...). */
object AppColors {
    val Gold = Color(0xFFE0A100)

    /** Nền gradient của các thẻ lớn (chữ trắng). */
    val heroGradient: Brush
        @Composable get() = LocalHeroGradient.current

    @Composable
    fun holiday(): Color = if (MaterialTheme.colorScheme.isDark()) Color(0xFFFF8A80) else Color(0xFFD32F2F)

    @Composable
    fun lucky(): Color = if (MaterialTheme.colorScheme.isDark()) Color(0xFF81C784) else Color(0xFF2E7D32)
}

private fun ColorScheme.isDark(): Boolean = background.red + background.green + background.blue < 1.5f

fun supportsDynamicColor(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
fun WidgetLichTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val dark = when (settings.darkMode) {
        DarkMode.SYSTEM -> isSystemInDarkTheme()
        DarkMode.LIGHT -> false
        DarkMode.DARK -> true
    }
    val palette = settings.palette
    val colorScheme: ColorScheme
    val gradient: Brush
    if (palette == Palette.DYNAMIC && supportsDynamicColor()) {
        val context = LocalContext.current
        colorScheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        val strong = dynamicLightColorScheme(context)
        gradient = Brush.linearGradient(listOf(strong.primary, strong.tertiary))
    } else {
        val p = if (palette == Palette.DYNAMIC) Palette.RED else palette
        colorScheme = if (dark) darkScheme(p) else lightScheme(p)
        gradient = Brush.linearGradient(listOf(p.gradientStart, p.gradientEnd))
    }
    CompositionLocalProvider(LocalHeroGradient provides gradient) {
        MaterialTheme(colorScheme = colorScheme, typography = Typography(), content = content)
    }
}
