package io.github.rainysanityy.rechner

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.rainysanityy.rechner.ui.CalculatorScreen
import io.github.rainysanityy.rechner.ui.RechnerTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // Schon vor dem ersten Frame: keine Screenshots, keine Bildschirmaufnahme,
        // kein Inhalt in der App-Übersicht.
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        applyScreenProtection(true)

        // Tapjacking-Schutz: Eingaben verwerfen, solange ein fremdes Fenster die App überdeckt.
        window.decorView.filterTouchesWhenObscured = true

        setContent {
            var protect by rememberSaveable { mutableStateOf(true) }
            LaunchedEffect(protect) { applyScreenProtection(protect) }

            RechnerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    CalculatorScreen(
                        screenProtection = protect,
                        onScreenProtectionChange = { protect = it },
                    )
                }
            }
        }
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
