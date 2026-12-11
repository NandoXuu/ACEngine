package com.cengine.ide.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.cengine.ide.editor.TextMateSetup
import io.github.rosemoe.sora.langs.textmate.TextMateColorScheme
import io.github.rosemoe.sora.langs.textmate.TextMateLanguage
import io.github.rosemoe.sora.langs.textmate.registry.ThemeRegistry
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme
import java.io.File

private class EditorHandle {
    var editor: CodeEditor? = null
}

@Composable
fun SourceEditor(file: File, onClose: (saved: Boolean) -> Unit) {
    val dark = false
    val handle = remember { EditorHandle() }
    val initialText = remember(file) { runCatching { file.readText() }.getOrDefault("") }
    remember(dark) { TextMateSetup.applyTheme(dark) }

    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFFFFECEA)),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(
                text = file.nameWithoutExtension.replaceFirstChar { it.uppercase() } + " — AndroidCEngine",
                modifier = Modifier.weight(1f),
                color = Color(0xFF332927),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
            )
            TextButton(onClick = { handle.editor?.undo() }) { Text("↶", color = Color(0xFF332927), style = MaterialTheme.typography.headlineSmall) }
            TextButton(onClick = { handle.editor?.redo() }) { Text("↷", color = Color(0xFF8C8583), style = MaterialTheme.typography.headlineSmall) }
            TextButton(onClick = { onClose(false) }) { Text("⋮", color = Color(0xFF332927), style = MaterialTheme.typography.headlineSmall) }
        }
        AndroidView(
            modifier = Modifier.fillMaxWidth().weight(1f),
            factory = { context ->
                CodeEditor(context).apply {
                    colorScheme = TextMateColorScheme.create(ThemeRegistry.getInstance()).apply {
                        setColor(
                            EditorColorScheme.BLOCK_LINE,
                            android.graphics.Color.parseColor(if (dark) "#40FFFFFF" else "#30000000"),
                        )
                        setColor(
                            EditorColorScheme.BLOCK_LINE_CURRENT,
                            android.graphics.Color.parseColor(if (dark) "#8054C8FF" else "#A02196F3"),
                        )
                    }
                    setBlockLineEnabled(true)
                    setWordwrap(false)
                    setLineNumberEnabled(true)
                    setEditorLanguage(TextMateLanguage.create("text.xml", true))
                    setText(initialText)
                    handle.editor = this
                }
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth().background(Color(0xFFFFF7F5)).padding(horizontal = 12.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("→", "{", "}", "(", ")", ",", ".", ";").forEach { symbol ->
                TextButton(onClick = {
                    handle.editor?.let { editor ->
                        editor.insertText(symbol, 1)
                    }
                }) { Text(symbol, color = Color(0xFF302B2A), style = MaterialTheme.typography.titleMedium) }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().background(Color(0xFFFFECEA)).padding(horizontal = 16.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(file.name, color = Color(0xFF6B5B58), modifier = Modifier.weight(1f))
            Text("Sora Editor · XML", color = Color(0xFF6B5B58))
            Button(onClick = {
                val text = handle.editor?.text?.toString() ?: return@Button
                onClose(runCatching { file.writeText(text) }.isSuccess)
            }) { Text("Salvar") }
        }
    }
}
