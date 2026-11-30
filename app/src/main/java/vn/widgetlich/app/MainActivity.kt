package vn.widgetlich.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import vn.widgetlich.app.data.SettingsRepository
import vn.widgetlich.app.data.EventRepository
import vn.widgetlich.app.status.StatusBarLunar
import vn.widgetlich.app.ui.AppRoot
import vn.widgetlich.app.ui.tet.TetMusic
import vn.widgetlich.app.ui.theme.WidgetLichTheme

class MainActivity : ComponentActivity() {
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        StatusBarLunar.update(this)
        val repo = EventRepository.get(this)
        val settingsRepo = SettingsRepository.get(this)
        setContent {
            val settings by settingsRepo.settings.collectAsState()
            WidgetLichTheme(settings) {
                AppRoot(repo, settingsRepo, settings)
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) TetMusic.stop()
        super.onDestroy()
    }
}
