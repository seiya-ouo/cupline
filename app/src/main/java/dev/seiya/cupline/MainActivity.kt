package dev.seiya.cupline

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.seiya.cupline.ui.CuplineRoot
import dev.seiya.cupline.ui.theme.CuplineTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as CuplineApp).container
        setContent {
            val themeMode by container.settingsRepository.themeMode
                .collectAsStateWithLifecycle(initialValue = "dark")
            val accentMode by container.settingsRepository.accentMode
                .collectAsStateWithLifecycle(initialValue = "orange")
            CuplineTheme(mode = themeMode, accent = accentMode) {
                CuplineRoot(container)
            }
        }
    }
}