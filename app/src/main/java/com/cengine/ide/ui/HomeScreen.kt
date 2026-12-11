package com.cengine.ide.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cengine.ide.launcher.LaunchableApp
import com.cengine.ide.launcher.loadLaunchableApps
import com.cengine.ide.launcher.openApp
import com.cengine.ide.launcher.performAction
import com.cengine.ide.project.ProjectLoader
import com.cengine.ide.render.ScreenPreview
import java.io.File

@Composable
fun HomeRoot(activeDirectory: File?, loadedAt: Long, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val result = remember(activeDirectory, loadedAt) {
        activeDirectory?.let { directory -> ProjectLoader().load(directory) }
    }
    val issues = result?.issues.orEmpty()
    val project = result?.project?.takeIf { issues.isEmpty() }
    var drawerOpen by remember { mutableStateOf(false) }
    val apps = remember(drawerOpen) { if (drawerOpen) loadLaunchableApps(context) else emptyList() }

    BackHandler(enabled = drawerOpen) { drawerOpen = false }

    Box(modifier = Modifier.fillMaxSize()) {
        if (project != null) {
            ScreenPreview(
                screen = project.screen,
                modifier = Modifier.fillMaxSize(),
                background = null,
                projectDirectory = project.directory,
                onAction = { action -> context.performAction(action) },
            )
        } else {
            FallbackHome(
                message = issues.firstOrNull()?.describe() ?: "Nenhum projeto ativo",
                onOpenSettings = onOpenSettings,
            )
        }
        Button(
            onClick = { drawerOpen = true },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(24.dp),
        ) { Text("Apps") }
        if (drawerOpen) {
            AppDrawer(
                apps = apps,
                onLaunch = { app -> context.openApp(app.packageName) },
                onClose = { drawerOpen = false },
            )
        }
    }
}

@Composable
private fun FallbackHome(message: String, onOpenSettings: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.92f))
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("AndroidCEngine em modo de segurança", style = MaterialTheme.typography.titleMedium)
        Text(message, color = MaterialTheme.colorScheme.error)
        Button(onClick = onOpenSettings) { Text("Escolher launcher padrão") }
    }
}

@Composable
private fun AppDrawer(
    apps: List<LaunchableApp>,
    onLaunch: (LaunchableApp) -> Unit,
    onClose: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Apps", style = MaterialTheme.typography.titleLarge, modifier = Modifier.fillMaxWidth(0.8f))
                TextButton(onClick = onClose) { Text("Fechar") }
            }
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(apps, key = { app -> app.packageName }) { app ->
                    Text(
                        text = app.label,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLaunch(app) }
                            .padding(vertical = 14.dp),
                    )
                }
            }
        }
    }
}
