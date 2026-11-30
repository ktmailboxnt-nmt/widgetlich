package vn.widgetlich.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFFB71C1C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD5),
    onPrimaryContainer = Color(0xFF410001),
    secondary = Color(0xFF8C5000),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE3B3),
    onSecondaryContainer = Color(0xFF2B1700),
    tertiary = Color(0xFFE65100),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDBCB),
    onTertiaryContainer = Color(0xFF341100),
    background = Color(0xFFFFFBF8),
    onBackground = Color(0xFF231918),
    surface = Color(0xFFFFFBF8),
    onSurface = Color(0xFF231918),
    surfaceVariant = Color(0xFFF5E6E3),
    onSurfaceVariant = Color(0xFF534341),
    surfaceContainer = Color(0xFFFCEEEB),
    surfaceContainerHigh = Color(0xFFF6E8E5),
    surfaceContainerLow = Color(0xFFFFF4F2),
    outline = Color(0xFF857370),
    outlineVariant = Color(0xFFD8C2BE),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB4A9),
    onPrimary = Color(0xFF690002),
    primaryContainer = Color(0xFF8F0E0E),
    onPrimaryContainer = Color(0xFFFFDAD5),
    secondary = Color(0xFFFFB95C),
    onSecondary = Color(0xFF4A2800),
    secondaryContainer = Color(0xFF5A3A00),
    onSecondaryContainer = Color(0xFFFFDDB3),
    tertiary = Color(0xFFFFB68E),
    onTertiary = Color(0xFF552000),
    tertiaryContainer = Color(0xFF793000),
    onTertiaryContainer = Color(0xFFFFDBCB),
    background = Color(0xFF181211),
    onBackground = Color(0xFFF1DFDC),
    surface = Color(0xFF181211),
    onSurface = Color(0xFFF1DFDC),
    surfaceVariant = Color(0xFF534341),
    onSurfaceVariant = Color(0xFFD8C2BE),
    surfaceContainer = Color(0xFF261D1C),
    surfaceContainerHigh = Color(0xFF312827),
    surfaceContainerLow = Color(0xFF201A19),
    outline = Color(0xFFA08C89),
    outlineVariant = Color(0xFF534341),
)

/** Màu riêng của ứng dụng (ngày lễ, sự kiện...). */
object AppColors {
    val HeroGradient = Brush.linearGradient(listOf(Color(0xFFC62828), Color(0xFFEF6C00)))
    val Gold = Color(0xFFE0A100)

    @Composable
    fun holiday(): Color = if (isSystemInDarkTheme()) Color(0xFFFF8A80) else Color(0xFFD32F2F)

    @Composable
    fun lucky(): Color = if (isSystemInDarkTheme()) Color(0xFF81C784) else Color(0xFF2E7D32)
}

@Composable
fun WidgetLichTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = Typography(),
        content = content,
    )
}
