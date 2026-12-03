package io.appfactory.shelfmind

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.appfactory.shelfmind.data.AppSettings
import io.appfactory.shelfmind.data.AppThemeMode
import io.appfactory.shelfmind.platform.AppLocaleManager
import io.appfactory.shelfmind.ui.AppRoot
import io.appfactory.shelfmind.ui.ShelfTab
import io.appfactory.shelfmind.ui.theme.AppFactoryTheme

data class LaunchDirective(
    val tab: ShelfTab = ShelfTab.SHELF,
    val sharedImageUri: Uri? = null,
    val sharedText: String? = null,
    val eventId: Long = 0L,
)

class MainActivity : ComponentActivity() {
    private var directive by mutableStateOf(LaunchDirective())
    private var nextEventId = 1L

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        nextEventId = savedInstanceState?.getLong(KEY_NEXT_EVENT_ID, 1L) ?: 1L
        directive = if (savedInstanceState == null) parseIntent(intent) else LaunchDirective(eventId = 0L)
        val container = (application as ShelfMindApplication).container
        setContent {
            val settings by container.settings.settings.collectAsState(AppSettings())
            val systemDark = isSystemInDarkTheme()
            val darkTheme =
                when (settings.themeMode) {
                    AppThemeMode.SYSTEM -> systemDark
                    AppThemeMode.LIGHT -> false
                    AppThemeMode.DARK -> true
                }
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle =
                    if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle =
                    if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                )
                onDispose {}
            }
            AppFactoryTheme(
                darkTheme = darkTheme,
                dynamicColor = settings.dynamicColor,
                haptics = settings.haptics,
            ) {
                AppRoot(
                    container = container,
                    launchDirective = directive,
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_NEXT_EVENT_ID, nextEventId)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        directive = parseIntent(intent)
    }

    private fun parseIntent(intent: Intent?): LaunchDirective {
        val id = nextEventId++
        val action = intent?.action
        val mime = intent?.type.orEmpty()
        return when {
            intent == null -> LaunchDirective(eventId = id)
            action == Intent.ACTION_SEND && mime.startsWith("image/") ->
                LaunchDirective(tab = ShelfTab.SCAN, sharedImageUri = extractStreamUri(intent), eventId = id)
            action == Intent.ACTION_SEND && mime == "text/plain" ->
                LaunchDirective(
                    tab = ShelfTab.SCAN,
                    sharedText = intent.getStringExtra(Intent.EXTRA_TEXT),
                    eventId = id,
                )
            else -> {
                val tab =
                    when (intent.getStringExtra(EXTRA_TAB)) {
                        "scan" -> ShelfTab.SCAN
                        "chef" -> ShelfTab.CHEF
                        "grocery" -> ShelfTab.GROCERY
                        "settings" -> ShelfTab.SETTINGS
                        else -> ShelfTab.SHELF
                    }
                LaunchDirective(tab = tab, eventId = id)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun extractStreamUri(intent: Intent): Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
    } else {
        intent.getParcelableExtra(Intent.EXTRA_STREAM)
    }

    companion object {
        const val EXTRA_TAB = "tab"
        private const val KEY_NEXT_EVENT_ID = "next_event_id"
    }
}
