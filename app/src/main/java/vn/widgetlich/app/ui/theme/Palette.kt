package vn.widgetlich.app.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import vn.widgetlich.app.R

/** Bộ màu giao diện người dùng có thể chọn. */
enum class Palette(
    val label: String,
    val primary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val darkPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
    val gradientStart: Color,
    val gradientEnd: Color,
    @DrawableRes val widgetBackground: Int,
    @DrawableRes val widgetCell: Int,
) {
    RED(
        "Đỏ Tết", Color(0xFFB71C1C), Color(0xFFFFDAD5), Color(0xFF410001),
        Color(0xFFFFB4A9), Color(0xFF8F0E0E), Color(0xFFFFDAD5),
        Color(0xFFC62828), Color(0xFFEF6C00), R.drawable.widget_bg_red, R.drawable.widget_cell_red,
    ),
    JADE(
        "Xanh ngọc", Color(0xFF006A60), Color(0xFF9DF2E3), Color(0xFF00201C),
        Color(0xFF81D5C7), Color(0xFF005048), Color(0xFF9DF2E3),
        Color(0xFF00796B), Color(0xFF26A69A), R.drawable.widget_bg_jade, R.drawable.widget_cell_jade,
    ),
    BLUE(
        "Xanh biển", Color(0xFF0B57D0), Color(0xFFD3E3FD), Color(0xFF041E49),
        Color(0xFFA8C7FA), Color(0xFF0842A0), Color(0xFFD3E3FD),
        Color(0xFF1565C0), Color(0xFF42A5F5), R.drawable.widget_bg_blue, R.drawable.widget_cell_blue,
    ),
    PURPLE(
        "Tím mộng mơ", Color(0xFF6F35A5), Color(0xFFF2DAFF), Color(0xFF2A0052),
        Color(0xFFE0B6FF), Color(0xFF562086), Color(0xFFF2DAFF),
        Color(0xFF6A1B9A), Color(0xFFAB47BC), R.drawable.widget_bg_purple, R.drawable.widget_cell_purple,
    ),
    PINK(
        "Hồng đào", Color(0xFFA2195D), Color(0xFFFFD9E3), Color(0xFF3E001C),
        Color(0xFFFFB0CA), Color(0xFF7F0046), Color(0xFFFFD9E3),
        Color(0xFFD81B60), Color(0xFFFF8A80), R.drawable.widget_bg_pink, R.drawable.widget_cell_pink,
    ),
    GOLD(
        "Vàng kim", Color(0xFF7C5800), Color(0xFFFFDEA6), Color(0xFF271900),
        Color(0xFFF7BD48), Color(0xFF5E4200), Color(0xFFFFDEA6),
        Color(0xFFB8860B), Color(0xFFF2B705), R.drawable.widget_bg_gold, R.drawable.widget_cell_gold,
    ),
    /** Lấy màu theo hình nền (Material You, Android 12+). */
    DYNAMIC(
        "Theo hình nền", Color(0xFFB71C1C), Color(0xFFFFDAD5), Color(0xFF410001),
        Color(0xFFFFB4A9), Color(0xFF8F0E0E), Color(0xFFFFDAD5),
        Color(0xFFC62828), Color(0xFFEF6C00), R.drawable.widget_bg_dynamic, R.drawable.widget_cell_dynamic,
    ),
}
