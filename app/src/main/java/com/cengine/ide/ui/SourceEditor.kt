package com.cengine.ide.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.cengine.ide.editor.TextMateSetup
import io.github.rosemoe.sora.langs.textmate.TextMateColorScheme
import io.github.rosemoe.sora.langs.textmate.TextMateLanguage
import io.github.rosemoe.sora.langs.textmate.registry.ThemeRegistry
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme
import java.io.File

private val EditorBackground = Color(0xFF111116)
private val EditorBar = Color(0xFF15151B)
private val EditorText = Color(0xFFE6E1E9)
private val EditorMuted = Color(0xFFA9A4B0)
private val EditorAccent = Color(0xFFB8C6F5)
private val EditorDivider = Color(0xFF393640)

private class EditorHandle {
    var editor: CodeEditor? = null
}

@Composable
fun SourceEditor(
    file: File,
    projectDirectory: File? = file.parentFile?.parentFile,
    openFiles: List<File> = listOf(file),
    onRun: (() -> Unit)? = null,
    onSaved: (() -> Unit)? = null,
    onSelectFile: (File) -> Unit = {},
    onCloseTab: (File) -> Unit = {},
    onClose: (saved: Boolean) -> Unit,
) {
    val handle = remember(file) { EditorHandle() }
    var drawerOpen by remember(file) { mutableStateOf(false) }
    var moreOpen by remember(file) { mutableStateOf(false) }
    val initialText = remember(file) { runCatching { file.readText() }.getOrDefault("") }
    remember { TextMateSetup.applyTheme(true) }
    val saveCurrent: () -> Boolean = {
        val text = handle.editor?.text?.toString()
        text != null && runCatching { file.writeText(text) }.isSuccess
    }

    Column(Modifier.fillMaxSize().background(EditorBackground)) {
        // Xed editor action bar
        Row(
            Modifier.fillMaxWidth().height(54.dp).background(EditorBar).padding(horizontal = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { drawerOpen = !drawerOpen }) {
                Icon(Icons.Default.Menu, "Abrir arquivos", tint = EditorText)
            }
            IconButton(onClick = { handle.editor?.undo() }) {
                Icon(Icons.Default.Undo, "Desfazer", tint = EditorText)
            }
            IconButton(onClick = { handle.editor?.redo() }) {
                Icon(Icons.Default.Redo, "Refazer", tint = EditorText)
            }
            IconButton(onClick = {
                if (saveCurrent()) onSaved?.invoke()
            }) {
                Icon(Icons.Default.Save, "Salvar", tint = EditorAccent)
            }
            if (onRun != null) {
                IconButton(onClick = onRun) {
                    Icon(Icons.Default.PlayArrow, "Run", tint = EditorAccent)
                }
            }
            Text(
                file.name,
                color = EditorText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 4.dp),
            )
            IconButton(onClick = { moreOpen = true }) {
                Icon(Icons.Default.MoreVert, "Mais opções", tint = EditorText)
            }
            DropdownMenu(expanded = moreOpen, onDismissRequest = { moreOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Fechar editor") },
                    onClick = { moreOpen = false; onClose(saveCurrent()) },
                )
                DropdownMenuItem(
                    text = { Text("Ativar quebra de linha") },
                    onClick = { moreOpen = false; handle.editor?.setWordwrap(true) },
                )
            }
        }
        Divider(color = EditorDivider)
        // Open file tab, matching Xed's compact tab strip
        Row(
            Modifier.fillMaxWidth().height(38.dp).background(EditorBar)
                .horizontalScroll(rememberScrollState()).padding(horizontal = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            openFiles.forEach { tab ->
                val active = tab.absolutePath == file.absolutePath
                Row(
                    Modifier.background(if (active) Color(0xFF24232B) else EditorBar)
                        .clickable {
                            if (saveCurrent()) {
                                onSaved?.invoke()
                                onSelectFile(tab)
                            }
                        }.padding(start = 10.dp, end = 5.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        tab.name,
                        color = if (active) EditorAccent else EditorMuted,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        " × ",
                        color = EditorMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.clickable {
                            if (tab.absolutePath == file.absolutePath && !saveCurrent()) return@clickable
                            onCloseTab(tab)
                        }.padding(start = 4.dp),
                    )
                }
            }
        }
        Divider(color = EditorDivider)
        Row(Modifier.fillMaxWidth().weight(1f)) {
            if (drawerOpen) {
                Column(
                    Modifier.width(205.dp).fillMaxSize().background(Color(0xFF1D1B20))
                        .verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
                ) {
                    Text("PROJECT", color = EditorMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                    projectDirectory?.let { project ->
                        listOf("src", "assets", "fonts", "icons").forEach { folderName ->
                            val folder = File(project, folderName)
                            if (folder.exists()) {
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Default.FolderOpen, null, tint = EditorMuted, modifier = Modifier.size(15.dp))
                                    Text(folderName, color = EditorText, fontSize = 12.sp, modifier = Modifier.padding(start = 7.dp))
                                }
                                editorTreeFiles(folder).forEach { item ->
                                    Text(
                                        text = item.name,
                                        color = EditorText,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            if (item.extension.equals("xml", true)) {
                                                if (saveCurrent()) {
                                                    onSaved?.invoke()
                                                    onSelectFile(item)
                                                    drawerOpen = false
                                                }
                                            } else {
                                                val relativePath = runCatching {
                                                    item.relativeTo(project).invariantSeparatorsPath
                                                }.getOrDefault(item.name)
                                                handle.editor?.insertText(relativePath, relativePath.length)
                                                drawerOpen = false
                                            }
                                        }.padding(start = 31.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            key(file.absolutePath) {
                AndroidView(
                    modifier = Modifier.fillMaxSize().weight(1f),
                    factory = { context ->
                        CodeEditor(context).apply {
                            colorScheme = TextMateColorScheme.create(ThemeRegistry.getInstance()).apply {
                                setColor(EditorColorScheme.BLOCK_LINE, android.graphics.Color.parseColor("#303039"))
                                setColor(EditorColorScheme.BLOCK_LINE_CURRENT, android.graphics.Color.parseColor("#45475A"))
                                setColor(EditorColorScheme.LINE_NUMBER_BACKGROUND, android.graphics.Color.parseColor("#17171D"))
                            }
                            setBlockLineEnabled(true)
                            setWordwrap(false)
                            setLineNumberEnabled(true)
                            setHighlightCurrentLine(true)
                            setEditorLanguage(TextMateLanguage.create("text.xml", true))
                            setText(initialText)
                            handle.editor = this
                        }
                    },
                )
            }
        }
        Divider(color = EditorDivider)
        // Xed's extra-keys strip: horizontal, compact, always available above keyboard.
        Row(
            Modifier.fillMaxWidth().height(42.dp).background(EditorBar)
                .horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("->", "⌘", "←", "↑", "→", "↓", "=", "{", "}", "(", ")", "[", "]", "\"", "'", "/", ">").forEach { symbol ->
                Text(
                    symbol,
                    color = EditorText,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.clickable {
                        handle.editor?.insertText(symbol, 1)
                    }.padding(horizontal = 9.dp, vertical = 10.dp),
                )
            }
        }
        Divider(color = EditorDivider)
        Row(
            Modifier.fillMaxWidth().height(27.dp).background(EditorBar).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(file.parentFile?.name ?: "src", color = EditorMuted, fontSize = 10.sp, modifier = Modifier.weight(1f))
            Text("XML", color = EditorMuted, fontSize = 10.sp)
        }
    }
}

private fun editorTreeFiles(directory: File): List<File> {
    if (!directory.exists()) return emptyList()
    return directory.walkTopDown().filter { it.isFile }.sortedBy { it.relativeTo(directory).path }.toList()
}
