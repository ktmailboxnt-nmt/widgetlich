package vn.widgetlich.app.ui.settings

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.time.LocalDate
import kotlinx.coroutines.launch
import vn.widgetlich.app.data.AppSettings
import vn.widgetlich.app.data.Backup
import vn.widgetlich.app.data.CITIES
import vn.widgetlich.app.data.CalendarSync
import vn.widgetlich.app.data.DarkMode
import vn.widgetlich.app.data.DeviceCalendarRepository
import vn.widgetlich.app.data.EventRepository
import vn.widgetlich.app.data.EventType
import vn.widgetlich.app.data.PhotoStore
import vn.widgetlich.app.data.TetMode
import vn.widgetlich.app.desk.DeskClockActivity
import vn.widgetlich.app.status.StatusBarLunar
import vn.widgetlich.app.wallpaper.SkyWallpaperService
import vn.widgetlich.app.data.WeatherRepository
import vn.widgetlich.app.data.WidgetStyle
import vn.widgetlich.app.ui.components.SectionCard
import vn.widgetlich.app.ui.components.Stepper
import vn.widgetlich.app.ui.theme.Palette
import vn.widgetlich.app.ui.theme.supportsDynamicColor
import vn.widgetlich.app.widget.updateAllWidgets
import vn.widgetlich.app.work.DailyWorker
import vn.widgetlich.lunar.CanChi

@SuppressLint("MissingPermission")
private fun lastKnownLocation(context: Context): Location? {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    return listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
        .maxByOrNull { it.time }
}

private fun toast(context: Context, text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    repo: EventRepository,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val change: ((AppSettings) -> AppSettings) -> Unit = { transform ->
        onChange(transform)
        scope.launch { updateAllWidgets(context) }
    }
    var showCities by remember { mutableStateOf(false) }
    val deviceRepo = remember { DeviceCalendarRepository.get(context) }
    val calendars by deviceRepo.calendars.collectAsState()
    var showExport by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var showStopSync by remember { mutableStateOf(false) }
    val readCalendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            change { it.copy(deviceCalendar = true) }
            scope.launch { deviceRepo.refresh() }
        } else {
            toast(context, "Cần quyền đọc lịch để hiện sự kiện Google Lịch")
        }
    }
    val writeCalendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.all { it }) {
            scope.launch {
                deviceRepo.refresh()
                showExport = true
            }
        } else {
            toast(context, "Cần quyền ghi lịch để thêm sự kiện vào Google Lịch")
        }
    }
    var hasPhoto by remember { mutableStateOf(PhotoStore.hasPhoto(context)) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            runCatching { PhotoStore.save(context, uri) }
                .onSuccess {
                    hasPhoto = true
                    scope.launch { updateAllWidgets(context) }
                    toast(context, "Đã đặt ảnh. Thêm widget \"Ảnh & lịch\" ra màn hình chính.")
                }
                .onFailure { toast(context, "Không đọc được ảnh") }
        }
    }
    var showImportCode by remember { mutableStateOf(false) }

    fun useGps() {
        val loc = lastKnownLocation(context)
        if (loc == null) {
            toast(context, "Chưa lấy được vị trí. Hãy bật định vị rồi thử lại, hoặc chọn thành phố.")
        } else {
            change { it.copy(weatherCity = "gps", gpsLat = loc.latitude, gpsLon = loc.longitude) }
            scope.launch { WeatherRepository.get(context).refresh(force = true) }
        }
    }

    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) useGps() else toast(context, "Cần quyền vị trí để xem thời tiết nơi bạn ở")
    }

    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) {
            runCatching { Backup.writeText(context, uri, Backup.exportJson(repo)) }
                .onSuccess { toast(context, "Đã sao lưu ${repo.events.value.size} sự kiện, ${repo.notes.value.size} ghi chú") }
                .onFailure { toast(context, "Sao lưu thất bại: ${it.message}") }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { Backup.importJson(repo, Backup.readText(context, uri)) }
                .onSuccess { (events, notes) ->
                    toast(context, "Đã khôi phục $events sự kiện mới, $notes ghi chú")
                    DailyWorker.runNow(context)
                    scope.launch { updateAllWidgets(context) }
                }
                .onFailure { toast(context, "File không hợp lệ: ${it.message}") }
        }
    }
    val icsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")) { uri: Uri? ->
        if (uri != null) {
            runCatching { Backup.writeText(context, uri, Backup.buildIcs(repo.events.value, LocalDate.now(), years = 3)) }
                .onSuccess { toast(context, "Đã xuất file lịch. Mở calendar.google.com → Cài đặt → Nhập để thêm vào Google Calendar.") }
                .onFailure { toast(context, "Xuất file thất bại: ${it.message}") }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Cài đặt", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        SectionCard(title = "Màu giao diện") {
            Text(
                "Áp dụng cho cả app và widget.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Palette.entries
                    .filter { it != Palette.DYNAMIC || supportsDynamicColor() }
                    .forEach { palette ->
                        PaletteSwatch(palette, selected = settings.palette == palette) {
                            change { it.copy(palette = palette) }
                        }
                    }
            }
            Text("Chế độ sáng / tối", style = MaterialTheme.typography.titleSmall)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                DarkMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = settings.darkMode == mode,
                        onClick = { change { it.copy(darkMode = mode) } },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = DarkMode.entries.size),
                    ) { Text(mode.label) }
                }
            }
            SwitchRow("Hiệu ứng động", "Hoa đào, lá rơi, tuyết theo mùa; pháo hoa ngày Tết; lật trang lịch", settings.animations) { on ->
                change { it.copy(animations = on) }
            }
            SwitchRow("Bầu trời theo giờ", "Thẻ hôm nay đổi màu theo bình minh, ban ngày, hoàng hôn, đêm sao", settings.skyHero) { on ->
                change { it.copy(skyHero = on) }
            }
            Text("Chủ đề Tết (câu đối, lì xì, nhạc xuân)", style = MaterialTheme.typography.titleSmall)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                TetMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = settings.tetMode == mode,
                        onClick = { change { it.copy(tetMode = mode) } },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = TetMode.entries.size),
                    ) { Text(mode.label) }
                }
            }
            Text(
                "Tự động bật từ 23 tháng Chạp đến Rằm tháng Giêng.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard(title = "Widget") {
            Text("Nền widget", style = MaterialTheme.typography.titleSmall)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                WidgetStyle.entries.forEachIndexed { index, style ->
                    SegmentedButton(
                        selected = settings.widgetStyle == style,
                        onClick = { change { it.copy(widgetStyle = style) } },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = WidgetStyle.entries.size),
                    ) { Text(style.label) }
                }
            }
            Text("Ảnh cho widget \"Ảnh & lịch\"", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text(if (hasPhoto) "🖼️ Đổi ảnh" else "🖼️ Chọn ảnh") }
                if (hasPhoto) {
                    TextButton(onClick = {
                        PhotoStore.clear(context)
                        hasPhoto = false
                        scope.launch { updateAllWidgets(context) }
                    }) { Text("Xoá ảnh") }
                }
            }
            Text(
                "Nhấn giữ màn hình chính → Tiện ích (Widgets) → Lịch Việt. Có 8 widget: Đồng hồ lịch, " +
                    "Lịch xoay vòng, Ảnh & lịch, Lịch hôm nay, Ngày gọn, Lịch tuần, Lịch tháng, Đếm ngược.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard(title = "📲 Thanh trạng thái & hình nền") {
            SwitchRow(
                "Ngày âm trên thanh trạng thái",
                "Luôn thấy số ngày âm ở góc màn hình; kéo xuống xem Can Chi, giờ hoàng đạo",
                settings.statusBarLunar,
            ) { on ->
                change { it.copy(statusBarLunar = on) }
                StatusBarLunar.update(context)
                if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    toast(context, "Hãy cho phép Lịch Việt gửi thông báo trong Cài đặt Android để hiện ngày âm.")
                }
            }
            Text(
                "Máy Xiaomi / Redmi / POCO (HyperOS, MIUI): vào Cài đặt → Thông báo & Trung tâm điều khiển → " +
                    "Biểu tượng thông báo (thanh trạng thái) → bật. Một số máy chỉ hiện biểu tượng app thay vì số ngày âm; " +
                    "khi đó hãy dùng ô Lịch âm trong cài đặt nhanh hoặc widget.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Ô \"Lịch âm\" trong bảng cài đặt nhanh: kéo thanh thông báo xuống → bấm ✏️ (chỉnh sửa) → kéo ô Lịch âm vào.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider()
            Text("Hình nền động \"Bầu trời\"", style = MaterialTheme.typography.titleSmall)
            Text(
                "Trời đổi màu theo giờ thật, mặt trời, mây trôi, đêm sao và trăng đúng pha; hoa đào rơi dịp Tết.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SwitchRow("Hiện ngày dương & âm trên hình nền", "Tắt nếu màn hình chính đã có đồng hồ ngày tháng", settings.wallpaperShowDate) { on ->
                change { it.copy(wallpaperShowDate = on) }
            }
            FilledTonalButton(onClick = {
                val component = ComponentName(context, SkyWallpaperService::class.java)
                val direct = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                    .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
                val opened = runCatching { context.startActivity(direct) }.isSuccess ||
                    runCatching { context.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) }.isSuccess
                if (!opened) toast(context, "Máy không hỗ trợ hình nền động")
            }) { Text("🌌 Đặt làm hình nền") }
        }

        SectionCard(title = "🕰️ Lịch để bàn") {
            Text(
                "Đồng hồ to trên nền bầu trời theo giờ, ngày âm, trăng, thời tiết. Đặt điện thoại trên bàn như lịch để bàn.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = {
                    context.startActivity(Intent(context, DeskClockActivity::class.java))
                }) { Text("Mở ngay") }
                OutlinedButton(onClick = {
                    val opened = runCatching { context.startActivity(Intent(AndroidSettings.ACTION_DREAM_SETTINGS)) }.isSuccess ||
                        runCatching { context.startActivity(Intent(AndroidSettings.ACTION_DISPLAY_SETTINGS)) }.isSuccess
                    if (opened) toast(context, "Chọn \"Lịch Việt – Lịch để bàn\" làm trình bảo vệ màn hình, bật khi đang sạc.")
                }) { Text("Hiện khi sạc pin") }
            }
        }

        SectionCard(title = "Lịch") {
            SwitchRow("Tuần bắt đầu từ Chủ nhật", "Áp dụng cho lịch tháng và widget", settings.sundayFirst) { on ->
                change { it.copy(sundayFirst = on) }
            }
            SwitchRow("Đánh dấu ngày tốt trên lịch", "Chấm xanh dưới các ngày tốt", settings.showGoodDays) { on ->
                change { it.copy(showGoodDays = on) }
            }
        }

        SectionCard(title = "📅 Google Lịch") {
            Text(
                "Đọc trực tiếp lịch trên điện thoại, nơi app Google Lịch đã đồng bộ sẵn sự kiện của tài khoản Google. " +
                    "Không cần đăng nhập thêm.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SwitchRow("Hiện sự kiện Google Lịch", "Chấm màu trên lịch tháng, danh sách trong chi tiết ngày", settings.deviceCalendar) { on ->
                if (on && !deviceRepo.canRead()) {
                    readCalendarPermission.launch(Manifest.permission.READ_CALENDAR)
                } else {
                    change { it.copy(deviceCalendar = on) }
                    scope.launch { deviceRepo.refresh() }
                }
            }
            if (settings.deviceCalendar && calendars.isNotEmpty()) {
                Text("Chọn lịch muốn hiện", style = MaterialTheme.typography.titleSmall)
                calendars.forEach { cal ->
                    val visible = cal.id !in settings.hiddenCalendars
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                change {
                                    it.copy(
                                        hiddenCalendars = if (visible) it.hiddenCalendars + cal.id else it.hiddenCalendars - cal.id,
                                    )
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = visible, onCheckedChange = null)
                        Box(Modifier.size(12.dp).clip(CircleShape).background(Color(cal.color)))
                        Column(Modifier.weight(1f).padding(start = 8.dp)) {
                            Text(cal.name, style = MaterialTheme.typography.bodyLarge)
                            if (cal.account.isNotBlank() && cal.account != cal.name) {
                                Text(cal.account, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            HorizontalDivider()
            Text("Tự động ghi sang Google Lịch", style = MaterialTheme.typography.titleSmall)
            val syncCal = calendars.firstOrNull { it.id == settings.syncCalendarId }
            Text(
                if (settings.syncCalendarId > 0) {
                    "Đang bật · ghi vào \"${syncCal?.name ?: "lịch đã chọn"}\". Mỗi khi thêm, sửa, xoá ngày giỗ hay sự kiện, " +
                        "Google Lịch được cập nhật tự động (3 năm tới, đã đổi sang ngày dương)."
                } else {
                    "Ngày giỗ, sinh nhật âm lịch… sẽ tự xuất hiện trong Google Lịch (đã đổi sang ngày dương, 3 năm tới) " +
                        "và tự cập nhật khi bạn thay đổi. Xem được trên máy tính, chia sẻ lịch với gia đình."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    enabled = !exporting,
                    onClick = {
                        if (deviceRepo.canRead() && deviceRepo.canWrite()) {
                            scope.launch {
                                deviceRepo.refresh()
                                showExport = true
                            }
                        } else {
                            writeCalendarPermission.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
                        }
                    },
                ) {
                    Text(
                        when {
                            exporting -> "Đang đồng bộ…"
                            settings.syncCalendarId > 0 -> "Đổi lịch"
                            else -> "🔄 Bật tự động đồng bộ"
                        },
                    )
                }
                if (settings.syncCalendarId > 0) {
                    OutlinedButton(enabled = !exporting, onClick = {
                        exporting = true
                        scope.launch {
                            runCatching { CalendarSync.syncIfNeeded(context, force = true) }
                                .onSuccess { toast(context, "Đã đồng bộ ${it ?: 0} sự kiện") }
                            deviceRepo.refresh()
                            exporting = false
                        }
                    }) { Text("Đồng bộ ngay") }
                    TextButton(onClick = { showStopSync = true }) { Text("Tắt") }
                }
            }
        }

        SectionCard(title = "Thời tiết") {
            val place = when (settings.weatherCity) {
                "" -> "Đang tắt"
                "gps" -> "Vị trí hiện tại"
                else -> CITIES.firstOrNull { it.id == settings.weatherCity }?.name ?: "—"
            }
            Text("Địa điểm: $place", style = MaterialTheme.typography.bodyLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { showCities = true }) { Text("Chọn thành phố") }
                FilledTonalButton(onClick = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        useGps()
                    } else {
                        locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                }) { Text("📍 Vị trí của tôi") }
                if (settings.weatherCity.isNotEmpty()) {
                    TextButton(onClick = {
                        change { it.copy(weatherCity = "") }
                        WeatherRepository.get(context).clear()
                    }) { Text("Tắt") }
                }
            }
            Text(
                "Dự báo 10 ngày từ Open-Meteo, hiện trên lịch và widget Đồng hồ.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard(title = "Năm sinh của bạn") {
            val year = settings.birthYear
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (year == null) "Bật để cảnh báo ngày xung tuổi và lọc khi chọn ngày tốt"
                    else "Tuổi ${CanChi.yearName(year)} (con ${CanChi.zodiacAnimal(year).lowercase()})",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Switch(
                    checked = year != null,
                    onCheckedChange = { on -> change { it.copy(birthYear = if (on) 1990 else null) } },
                )
            }
            if (year != null) {
                Stepper("Năm", year, 1920..LocalDate.now().year, { y -> change { it.copy(birthYear = y) } })
                Stepper("Nhanh ±10", year, 1920..LocalDate.now().year, { y -> change { it.copy(birthYear = y) } }, step = 10)
                Text(
                    "Tính theo năm âm lịch: nếu sinh trước Tết thì chọn năm trước đó.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SectionCard(title = "Dữ liệu & chia sẻ") {
            Text(
                "Sao lưu ra file (có thể chọn lưu vào Google Drive trong hộp thoại lưu file) để không mất dữ liệu khi đổi máy.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { backupLauncher.launch("lich-viet-sao-luu-${LocalDate.now()}.json") }) {
                    Text("☁️ Sao lưu")
                }
                FilledTonalButton(onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }) {
                    Text("📥 Khôi phục")
                }
                FilledTonalButton(onClick = { icsLauncher.launch("lich-viet.ics") }) {
                    Text("📅 Xuất Google Calendar")
                }
            }
            Text("Chia sẻ ngày giỗ cho người thân", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val gio = repo.events.value.filter { it.type == EventType.GIO }
                    if (gio.isEmpty()) {
                        toast(context, "Chưa có ngày giỗ nào để chia sẻ")
                    } else {
                        val text = "Ngày giỗ dòng họ (${gio.size}): " + gio.joinToString(", ") { it.title } +
                            "\n\nMở app Lịch Việt → Cài đặt → Nhập mã chia sẻ, rồi dán toàn bộ tin nhắn này:\n" +
                            Backup.shareCode(gio)
                        val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                        context.startActivity(Intent.createChooser(intent, "Chia sẻ ngày giỗ"))
                    }
                }) { Text("📤 Chia sẻ ngày giỗ") }
                OutlinedButton(onClick = { showImportCode = true }) { Text("🔑 Nhập mã chia sẻ") }
            }
        }

        Text(
            "Lịch Việt · Lịch âm tính theo thuật toán thiên văn, múi giờ Việt Nam (UTC+7). " +
                "Thông tin xem ngày mang tính tham khảo.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showStopSync) {
        AlertDialog(
            onDismissRequest = { showStopSync = false },
            title = { Text("Tắt tự động đồng bộ?") },
            text = { Text("Bạn có muốn xoá luôn các sự kiện Lịch Việt đã ghi trong Google Lịch không?") },
            confirmButton = {
                TextButton(onClick = {
                    showStopSync = false
                    scope.launch {
                        runCatching { CalendarSync.disable(context, removeExported = true) }
                        deviceRepo.refresh()
                        toast(context, "Đã tắt và xoá sự kiện đã ghi")
                    }
                }) { Text("Tắt và xoá") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showStopSync = false
                    scope.launch { CalendarSync.disable(context, removeExported = false) }
                }) { Text("Chỉ tắt") }
            },
        )
    }

    if (showExport) {
        val writable = calendars.filter { it.writable }
        AlertDialog(
            onDismissRequest = { showExport = false },
            title = { Text("Tự động ghi vào lịch nào?") },
            text = {
                if (writable.isEmpty()) {
                    Text("Không tìm thấy lịch có thể ghi. Hãy mở app Google Lịch và đăng nhập tài khoản Google trước.")
                } else {
                    LazyColumn(Modifier.heightIn(max = 420.dp)) {
                        items(writable) { cal ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showExport = false
                                        exporting = true
                                        val previous = settings.syncCalendarId
                                        scope.launch {
                                            runCatching {
                                                // Đổi sang lịch khác: xoá bản đã ghi ở lịch cũ.
                                                if (previous > 0 && previous != cal.id) {
                                                    deviceRepo.exportToCalendar(previous, emptyList())
                                                }
                                                onChange { it.copy(syncCalendarId = cal.id) }
                                                CalendarSync.syncIfNeeded(context, force = true)
                                            }
                                                .onSuccess { n ->
                                                    toast(context, "Đã bật tự động đồng bộ: ghi ${n ?: 0} sự kiện vào \"${cal.name}\".")
                                                    deviceRepo.refresh()
                                                }
                                                .onFailure { toast(context, "Không ghi được: ${it.message}") }
                                            exporting = false
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(Color(cal.color)))
                                Column(Modifier.padding(start = 10.dp)) {
                                    Text(cal.name, style = MaterialTheme.typography.bodyLarge)
                                    Text(cal.account, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showExport = false }) { Text("Huỷ") } },
        )
    }

    if (showCities) {
        AlertDialog(
            onDismissRequest = { showCities = false },
            title = { Text("Chọn thành phố") },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(CITIES) { city ->
                        Text(
                            city.name,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    change { it.copy(weatherCity = city.id) }
                                    scope.launch { WeatherRepository.get(context).refresh(force = true) }
                                    showCities = false
                                }
                                .padding(vertical = 12.dp),
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCities = false }) { Text("Đóng") } },
        )
    }

    if (showImportCode) {
        var code by remember { mutableStateOf(clipboard.getText()?.text?.takeIf { "LICHVIET1:" in it } ?: "") }
        AlertDialog(
            onDismissRequest = { showImportCode = false },
            title = { Text("Nhập mã chia sẻ") },
            text = {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Dán tin nhắn có mã LICHVIET1:…") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    runCatching { repo.importEvents(Backup.parseShareCode(code)) }
                        .onSuccess {
                            toast(context, "Đã thêm $it ngày giỗ mới")
                            DailyWorker.runNow(context)
                            showImportCode = false
                        }
                        .onFailure { toast(context, "Mã không hợp lệ") }
                }) { Text("Nhập") }
            },
            dismissButton = { TextButton(onClick = { showImportCode = false }) { Text("Huỷ") } },
        )
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun PaletteSwatch(palette: Palette, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(
                    if (palette == Palette.DYNAMIC) {
                        Brush.sweepGradient(listOf(Color(0xFFE53935), Color(0xFFFFB300), Color(0xFF43A047), Color(0xFF1E88E5), Color(0xFF8E24AA), Color(0xFFE53935)))
                    } else {
                        Brush.linearGradient(listOf(palette.gradientStart, palette.gradientEnd))
                    },
                )
                .border(if (selected) 3.dp else 0.dp, if (selected) cs.onSurface else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Text("✓", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Text(
            palette.label,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
