package vn.widgetlich.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import vn.widgetlich.app.data.DeviceCalendarRepository
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.widgetlich.app.data.CalendarSync
import vn.widgetlich.app.data.AppSettings
import vn.widgetlich.app.data.EventRepository
import vn.widgetlich.app.data.EventType
import vn.widgetlich.app.data.SettingsRepository
import vn.widgetlich.app.data.UserEvent
import vn.widgetlich.app.data.WeatherRepository
import vn.widgetlich.app.ui.calendar.CalendarScreen
import vn.widgetlich.app.ui.events.AddEventDialog
import vn.widgetlich.app.ui.events.EventsScreen
import vn.widgetlich.app.ui.settings.SettingsScreen
import vn.widgetlich.app.ui.tools.ToolsScreen
import vn.widgetlich.app.widget.updateAllWidgets
import vn.widgetlich.app.work.DailyWorker

private data class Tab(val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("Lịch", Icons.Filled.DateRange),
    Tab("Tiện ích", Icons.Filled.Star),
    Tab("Sự kiện", Icons.Filled.Favorite),
    Tab("Cài đặt", Icons.Filled.Settings),
)

@Composable
fun AppRoot(repo: EventRepository, settingsRepo: SettingsRepository, settings: AppSettings) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var selectedEpochDay by rememberSaveable { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    val selected = LocalDate.ofEpochDay(selectedEpochDay)
    val events by repo.events.collectAsState()
    val notes by repo.notes.collectAsState()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val weatherRepo = remember { WeatherRepository.get(context) }
    val weather by weatherRepo.weather.collectAsState()

    LaunchedEffect(settings.weatherCity, settings.gpsLat, settings.gpsLon) {
        weatherRepo.refresh(force = false)
    }

    // Sự kiện Google Lịch (lịch trên máy): tải lại khi đổi cài đặt và mỗi lần mở lại app.
    val deviceRepo = remember { DeviceCalendarRepository.get(context) }
    val deviceEvents by deviceRepo.events.collectAsState()
    LaunchedEffect(settings.deviceCalendar, settings.hiddenCalendars) { deviceRepo.refresh() }

    // Tự động ghi sang Google Lịch khi sự kiện thay đổi (chờ 2 giây để gộp nhiều thay đổi liên tiếp).
    LaunchedEffect(events, settings.syncCalendarId) {
        if (settings.syncCalendarId > 0) {
            delay(2_000)
            runCatching { CalendarSync.syncIfNeeded(context) }
                .onSuccess { if (it != null) deviceRepo.refresh() }
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) scope.launch { deviceRepo.refresh() }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showEditor by remember { mutableStateOf(false) }
    var editorDate by remember { mutableStateOf<LocalDate?>(null) }
    var editing by remember { mutableStateOf<UserEvent?>(null) }
    var editorType by remember { mutableStateOf(EventType.GIO) }
    var editorDraft by remember { mutableStateOf(false) }

    fun openEditor(date: LocalDate?, event: UserEvent?, type: EventType = EventType.GIO, draft: Boolean = false) {
        editorDate = date
        editing = event
        editorType = type
        editorDraft = draft
        showEditor = true
    }

    fun saveEvent(event: UserEvent) {
        repo.upsert(event)
        DailyWorker.runNow(context)
        scope.launch { updateAllWidgets(context) }
    }

    val openDate: (LocalDate) -> Unit = {
        selectedEpochDay = it.toEpochDay()
        tab = 0
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                TABS.forEachIndexed { index, t ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Icon(t.icon, contentDescription = null) },
                        label = { Text(t.label) },
                    )
                }
            }
        },
        floatingActionButton = {
            if (tab == 2) {
                ExtendedFloatingActionButton(
                    onClick = { openEditor(null, null, EventType.BIRTHDAY) },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Thêm") },
                )
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            AnimatedContent(
                targetState = tab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "tab",
            ) { current ->
                when (current) {
                    0 -> CalendarScreen(
                        selected = selected,
                        onSelect = { selectedEpochDay = it.toEpochDay() },
                        events = events,
                        notes = notes,
                        weather = weather,
                        deviceEvents = deviceEvents,
                        settings = settings,
                        onSaveNote = { day, text -> repo.setNote(day, text) },
                        onAddEvent = { openEditor(it, null) },
                    )
                    1 -> ToolsScreen(settings = settings, onOpenDate = openDate)
                    2 -> EventsScreen(
                        repo = repo,
                        events = events,
                        onOpenDate = openDate,
                        onEdit = { openEditor(null, it) },
                        onAddGio = { openEditor(null, null, EventType.GIO) },
                        onQuickSave = {
                            saveEvent(it)
                            Toast.makeText(context, "Đã thêm \"${it.title}\"", Toast.LENGTH_SHORT).show()
                        },
                        onQuickEdit = { openEditor(null, it, it.type, draft = true) },
                    )
                    else -> SettingsScreen(
                        settings = settings,
                        repo = repo,
                        onChange = settingsRepo::update,
                    )
                }
            }
        }
    }

    if (showEditor) {
        AddEventDialog(
            initialDate = editorDate,
            editing = editing,
            initialType = editorType,
            isDraft = editorDraft,
            onDismiss = { showEditor = false },
            onSave = {
                showEditor = false
                saveEvent(it)
            },
        )
    }
}
