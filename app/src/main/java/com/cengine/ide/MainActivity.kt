package com.cengine.ide

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Modifier
import com.cengine.ide.launcher.LaunchGate
import com.cengine.ide.ui.EngineScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = androidx.compose.ui.graphics.Color(0xFFB8C6F5),
                    secondary = androidx.compose.ui.graphics.Color(0xFFAAA5B1),
                    background = androidx.compose.ui.graphics.Color(0xFF111116),
                    surface = androidx.compose.ui.graphics.Color(0xFF1D1B20),
                    onBackground = androidx.compose.ui.graphics.Color(0xFFE7E1EA),
                    onSurface = androidx.compose.ui.graphics.Color(0xFFE7E1EA),
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    EngineScreen(
                        root = filesDir,
                        onOpenHomeSettings = { startActivity(LaunchGate.homeSettingsIntent()) },
                    )
                }
            }
        }
    }
}
