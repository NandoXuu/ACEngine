package com.cengine.ide

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.cengine.ide.launcher.ActiveProjectStore
import com.cengine.ide.launcher.LaunchGate
import com.cengine.ide.ui.HomeRoot
import java.io.File

class HomeActivity : ComponentActivity() {

    private var activeDirectory: File? by mutableStateOf(null)
    private var loadedAt: Long by mutableStateOf(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFFB85E79), secondary = androidx.compose.ui.graphics.Color(0xFF8B6874), background = androidx.compose.ui.graphics.Color(0xFFFFF8F7), surface = androidx.compose.ui.graphics.Color(0xFFFFF8F7))) {
                HomeRoot(
                    activeDirectory = activeDirectory,
                    loadedAt = loadedAt,
                    onOpenSettings = {
                        startActivity(LaunchGate.homeRoleIntent(this) ?: LaunchGate.homeSettingsIntent())
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        activeDirectory = ActiveProjectStore(this).activeDirectory()
        loadedAt = System.currentTimeMillis()
    }
}
