package io.github.rainysanityy.rechner

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.rainysanityy.rechner.ui.CalculatorScreen
import io.github.rainysanityy.rechner.ui.RechnerTheme
import io.github.rainysanityy.rechner.ui.SettingsScreen

class MainActivity : ComponentActivity() {

    private lateinit var store: SettingsStore
    private var settings by mutableStateOf(Settings())

    /** Wird hochgezählt, wenn die App verlassen wurde und die Eingaben verworfen werden sollen. */
    private var clearSignal by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        store = SettingsStore(this)
        settings = store.load()

        // Schon vor dem ersten Frame: keine Screenshots, keine Bildschirmaufnahme,
        // kein Inhalt in der App-Übersicht.
        if (settings.screenProtection) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        applyScreenProtection(settings.screenProtection)

        // Tapjacking-Schutz: Eingaben verwerfen, solange ein fremdes Fenster die App überdeckt.
        window.decorView.filterTouchesWhenObscured = true

        setContent {
            val current = settings
            val dark = when (current.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            LaunchedEffect(current.screenProtection) { applyScreenProtection(current.screenProtection) }
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            var showSettings by rememberSaveable { mutableStateOf(false) }
            val stateHolder = rememberSaveableStateHolder()

            RechnerTheme(dark = dark, dynamicColor = current.dynamicColor) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    if (showSettings) {
                        BackHandler { showSettings = false }
                        SettingsScreen(
                            settings = current,
                            onSettingsChange = ::updateSettings,
                            onBack = { showSettings = false },
                        )
                    } else {
                        // Der Rechner-Zustand bleibt erhalten, während die Einstellungen offen sind.
                        stateHolder.SaveableStateProvider("calculator") {
                            CalculatorScreen(
                                settings = current,
                                clearSignal = clearSignal,
                                onSettingsChange = ::updateSettings,
                                onOpenSettings = { showSettings = true },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (settings.clearOnLeave && !isChangingConfigurations) {
            clearSignal++
        }
    }

    private fun updateSettings(updated: Settings) {
        settings = updated
        store.save(updated)
    }

    private fun applyScreenProtection(enabled: Boolean) {
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        setRecentsScreenshotEnabled(!enabled)
    }
}
