package vn.widgetlich.app.ui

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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import vn.widgetlich.app.widget.updateAllWidgets
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import java.time.LocalDate
import vn.widgetlich.app.data.EventRepository
import vn.widgetlich.app.ui.calendar.CalendarScreen
import vn.widgetlich.app.data.AppSettings
import vn.widgetlich.app.data.SettingsRepository
import vn.widgetlich.app.ui.settings.SettingsScreen
import vn.widgetlich.app.ui.tools.ToolsScreen
import vn.widgetlich.app.ui.events.AddEventDialog
import vn.widgetlich.app.ui.events.EventsScreen

private data class Tab(val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("Lịch", Icons.Filled.DateRange),
    Tab("Xem ngày", Icons.Filled.Star),
    Tab("Sự kiện", Icons.Filled.Favorite),
    Tab("Cài đặt", Icons.Filled.Settings),
)

@Composable
fun AppRoot(repo: EventRepository, settingsRepo: SettingsRepository, settings: AppSettings) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var selectedEpochDay by rememberSaveable { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    val selected = LocalDate.ofEpochDay(selectedEpochDay)
    val events by repo.events.collectAsState()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showAdd by remember { mutableStateOf(false) }
    var addFor by remember { mutableStateOf<LocalDate?>(null) }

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
                    onClick = {
                        addFor = null
                        showAdd = true
                    },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Thêm") },
                )
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (tab) {
                0 -> CalendarScreen(
                    selected = selected,
                    onSelect = { selectedEpochDay = it.toEpochDay() },
                    events = events,
                    settings = settings,
                    onAddEvent = {
                        addFor = it
                        showAdd = true
                    },
                )
                1 -> ToolsScreen(settings = settings, onOpenDate = openDate)
                2 -> EventsScreen(repo = repo, events = events, onOpenDate = openDate)
                else -> SettingsScreen(settings = settings, onChange = settingsRepo::update)
            }
        }
    }

    if (showAdd) {
        AddEventDialog(
            initialDate = addFor,
            onDismiss = { showAdd = false },
            onSave = {
                repo.add(it)
                showAdd = false
                scope.launch { updateAllWidgets(context) }
            },
        )
    }
}
