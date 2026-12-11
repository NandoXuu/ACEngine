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
            MaterialTheme(colorScheme = darkColorScheme(
                primary = androidx.compose.ui.graphics.Color(0xFFFFB95C),
                onPrimary = androidx.compose.ui.graphics.Color(0xFF382000),
                secondary = androidx.compose.ui.graphics.Color(0xFFD9B98F),
                background = androidx.compose.ui.graphics.Color(0xFF211C17),
                surface = androidx.compose.ui.graphics.Color(0xFF29231C),
                surfaceVariant = androidx.compose.ui.graphics.Color(0xFF393027),
                onBackground = androidx.compose.ui.graphics.Color(0xFFE9DED2),
                onSurface = androidx.compose.ui.graphics.Color(0xFFE9DED2),
                onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFCBBBA8),
                outline = androidx.compose.ui.graphics.Color(0xFF55483A),
            )) {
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
