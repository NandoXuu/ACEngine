package com.cengine.ide

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.Modifier
import com.cengine.ide.launcher.LaunchGate
import com.cengine.ide.ui.EngineScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFFB85E79), secondary = androidx.compose.ui.graphics.Color(0xFF8B6874), background = androidx.compose.ui.graphics.Color(0xFFFFF8F7), surface = androidx.compose.ui.graphics.Color(0xFFFFF8F7))) {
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
