package com.cengine.ide.ui

import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.cengine.ide.launcher.ActiveProjectStore
import com.cengine.ide.launcher.LaunchGate
import com.cengine.ide.launcher.performAction
import com.cengine.ide.model.LoadedProject
import com.cengine.ide.model.ProjectIssue
import com.cengine.ide.model.ProjectLayout
import com.cengine.ide.model.UiNode
import com.cengine.ide.project.AssetFolder
import com.cengine.ide.project.ImportFolderStore
import com.cengine.ide.project.ProjectFactory
import com.cengine.ide.project.ProjectLoader
import com.cengine.ide.project.ProjectPackager
import com.cengine.ide.project.SafImporter
import com.cengine.ide.render.ScreenPreview
import java.io.File

private val XedBackground = Color(0xFF111116)
private val XedPanel = Color(0xFF1D1B20)
private val XedPanelRaised = Color(0xFF28262D)
private val XedText = Color(0xFFE7E1EA)
private val XedMuted = Color(0xFFAAA5B1)
private val XedAccent = Color(0xFFB8C6F5)
private val XedLine = Color(0xFF393640)

private val ZIP_MIME_TYPES = arrayOf(
    "application/zip",
    "application/x-zip-compressed",
    "application/octet-stream",
)
private val ASSET_MIME_TYPES = arrayOf(
    "image/*", "font/*", "application/x-font-ttf", "application/x-font-otf",
    "application/octet-stream",
)

@Composable
fun EngineScreen(root: File, onOpenHomeSettings: () -> Unit) {
    val context = LocalContext.current
    val projectsDirectory = remember { File(root, "projects").apply { mkdirs() } }
    val exportsDirectory = remember { File(root, "exports").apply { mkdirs() } }
    val loader = remember { ProjectLoader() }
    val factory = remember { ProjectFactory() }
    val packager = remember { ProjectPackager() }
    val store = remember { ActiveProjectStore(context) }
    val importer = remember { SafImporter(context.contentResolver) }
    val importFolders = remember { ImportFolderStore(context) }

    var projects by remember { mutableStateOf(listProjects(projectsDirectory)) }
    var activeDirectory by remember { mutableStateOf(store.activeDirectory()) }
    var selected by remember { mutableStateOf(store.activeDirectory()?.takeIf { it.exists() }) }
    var selectedFile by remember { mutableStateOf<File?>(null) }
    var openEditors by remember { mutableStateOf<List<File>>(emptyList()) }
    var issues by remember { mutableStateOf<List<ProjectIssue>>(emptyList()) }
    var status by remember { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf<UiNode?>(null) }
    var previewDirectory by remember { mutableStateOf<File?>(null) }
    var editing by remember { mutableStateOf<File?>(null) }
    var agslPending by remember { mutableStateOf<LoadedProject?>(null) }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var developer by remember { mutableStateOf("") }
    var version by remember { mutableStateOf("1.0.0") }
    var folderName by remember { mutableStateOf(importFolders.folderName()) }
    var zipFiles by remember { mutableStateOf(importFolders.zipFiles()) }
    var assetFolder by remember { mutableStateOf<AssetFolder?>(null) }
    var drawerOpen by remember { mutableStateOf(true) }
    var createDialog by remember { mutableStateOf(false) }
    var moreMenu by remember { mutableStateOf(false) }

    fun validateProject(directory: File) {
        val result = loader.load(directory)
        issues = result.issues
        status = if (result.issues.isEmpty()) "Nenhum erro encontrado" else "Erros encontrados"
    }
    fun runProject(directory: File) {
        val result = loader.load(directory)
        issues = result.issues
        val project = result.project
        if (project == null || result.issues.isNotEmpty()) {
            status = "Corrija os erros antes de executar"
            return
        }
        if (LaunchGate.usesAgsl(project.screen) && !LaunchGate.supportsAgsl()) {
            agslPending = project
        } else {
            previewDirectory = project.directory
            preview = project.screen
        }
    }
    val roleRequest = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        status = if (LaunchGate.isDefaultHome(context)) "Projeto ativo como launcher"
        else "O launcher não foi definido como padrão"
    }
    fun activateLauncher(directory: File) {
        val result = loader.load(directory)
        issues = result.issues
        if (result.project == null || result.issues.isNotEmpty()) {
            status = "Corrija os erros antes de ativar como launcher"
            return
        }
        store.activate(directory)
        activeDirectory = directory
        val intent = LaunchGate.homeRoleIntent(context)
        if (intent != null) roleRequest.launch(intent)
        else if (LaunchGate.isDefaultHome(context)) status = "Projeto ativo como launcher"
        else {
            status = "Defina o launcher nas configurações"
            context.startActivity(LaunchGate.homeSettingsIntent())
        }
    }
    fun exportProject(directory: File) {
        runCatching { packager.export(directory, exportsDirectory) }
            .onSuccess { status = "Pacote gerado: ${it.name}" }
            .onFailure { status = "Erro ao empacotar: ${it.message}" }
    }
    fun showImported(directory: File, message: String) {
        projects = listProjects(projectsDirectory)
        selected = directory
        selectedFile = null
        issues = loader.load(directory).issues
        status = message
    }
    fun importZipFrom(source: Uri) {
        runCatching { importer.extractProject(source, projectsDirectory, context.cacheDir) }
            .onSuccess { showImported(it, "Projeto importado: ${it.name}") }
            .onFailure { status = "Erro ao importar ZIP: ${it.message}" }
    }
    fun importAssetsTo(directory: File, uris: List<Uri>) {
        var imported = 0
        val errors = mutableListOf<String>()
        uris.forEach { uri ->
            runCatching { importer.importAsset(uri, directory, assetFolder) }
                .onSuccess { imported++ }
                .onFailure { errors.add(it.message ?: "erro desconhecido") }
        }
        issues = loader.load(directory).issues
        status = if (errors.isEmpty()) "Assets importados: $imported"
        else "Assets importados: $imported · falhas: ${errors.joinToString()}"
    }

    fun openSourceEditor(file: File) {
        if (openEditors.none { it.absolutePath == file.absolutePath }) {
            openEditors = openEditors + file
        }
        selectedFile = file
        editing = file
    }

    val pickZip = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) importZipFrom(it)
    }
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) runCatching { importFolders.rememberFolder(uri) }
            .onSuccess {
                folderName = importFolders.folderName()
                zipFiles = importFolders.zipFiles()
                status = "Pasta selecionada"
            }
            .onFailure { status = "Não foi possível acessar a pasta: ${it.message}" }
    }
    val pickAssets = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        selected?.let { directory -> if (uris.isNotEmpty()) importAssetsTo(directory, uris) }
    }

    if (preview != null) {
        Box(Modifier.fillMaxSize().background(XedBackground)) {
            ScreenPreview(
                screen = preview!!,
                modifier = Modifier.fillMaxSize(),
                projectDirectory = previewDirectory,
                onAction = { context.performAction(it) },
            )
            TextButton(
                onClick = { preview = null; previewDirectory = null },
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
            ) { Text("←  Voltar ao Xed workspace", color = XedText) }
        }
        return
    }
    if (editing != null) {
        SourceEditor(
            file = editing!!,
            projectDirectory = selected,
            openFiles = openEditors,
            onRun = { selected?.let(::runProject) },
            onSaved = { status = "Salvo: ${editing!!.name}" },
            onSelectFile = { openSourceEditor(it) },
            onCloseTab = { tab ->
                openEditors = openEditors.filterNot { it.absolutePath == tab.absolutePath }
                if (editing?.absolutePath == tab.absolutePath) {
                    editing = openEditors.lastOrNull()
                }
            },
        ) { saved ->
            if (saved) {
                status = "Arquivo salvo"
                editing = null
            } else {
                status = "Não foi possível salvar o arquivo"
            }
        }
        return
    }

    Row(Modifier.fillMaxSize().background(XedBackground)) {
        // Xed-style compact navigation rail
        Column(
            Modifier.width(58.dp).fillMaxSize().background(Color(0xFF121218)).padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RailItem(Icons.Default.Home, "home", selectedFile == null && selected == null) {
                selected = null; selectedFile = null
            }
            RailItem(Icons.Default.FolderOpen, "files", drawerOpen) { drawerOpen = !drawerOpen }
            RailItem(Icons.Default.Add, "add", false) { createDialog = true }
            RailItem(Icons.Default.UploadFile, "import", false) { pickZip.launch(ZIP_MIME_TYPES) }
            Spacer(Modifier.weight(1f))
            RailItem(Icons.Default.Settings, "settings", false, onOpenHomeSettings)
        }

        if (drawerOpen) {
            Column(
                Modifier.width(238.dp).fillMaxSize().background(XedPanel),
            ) {
                Row(
                    Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("PROJECT", color = XedMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = { createDialog = true }) {
                        Icon(Icons.Default.Add, null, tint = XedText)
                    }
                }
                Divider(color = XedLine)
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
                ) {
                    Text("WORKSPACE", color = XedMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                    if (projects.isEmpty()) {
                        Text("Nenhum projeto", color = XedMuted, fontSize = 12.sp, modifier = Modifier.padding(14.dp))
                    }
                    projects.forEach { project ->
                        Row(
                            Modifier.fillMaxWidth()
                                .background(if (project == selected) XedPanelRaised else Color.Transparent)
                                .clickable { selected = project; selectedFile = null; issues = emptyList() }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.Folder, null, tint = if (project == selected) XedAccent else XedMuted, modifier = Modifier.size(17.dp))
                            Text(project.name, color = XedText, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 9.dp))
                        }
                        if (project == selected) {
                            FileTreeSection("src", File(project, ProjectLayout.SOURCE_DIR), true) { file ->
                                selectedFile = file
                                if (file.extension.equals("xml", true)) openSourceEditor(file)
                                else status = "Arquivo selecionado: ${file.name}"
                            }
                            FileTreeSection("assets", File(project, "assets"), false) { file ->
                                selectedFile = file
                                status = "Asset selecionado: ${file.name}"
                            }
                            FileTreeSection("fonts", File(project, "fonts"), false) { file ->
                                selectedFile = file
                                status = "Fonte selecionada: ${file.name}"
                            }
                            FileTreeSection("icons", File(project, "icons"), false) { file ->
                                selectedFile = file
                                status = "Ícone selecionado: ${file.name}"
                            }
                        }
                    }
                }
                Divider(color = XedLine)
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    WorkspaceAction("Validar", Icons.Default.Verified) { selected?.let(::validateProject) }
                    WorkspaceAction("Importar assets", Icons.Default.Image) { if (selected != null) pickAssets.launch(ASSET_MIME_TYPES) }
                    Text("DESTINO DOS ASSETS", color = XedMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 7.dp, top = 5.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        TextButton(onClick = { assetFolder = null }) {
                            Text(if (assetFolder == null) "• auto" else "auto", color = XedAccent, fontSize = 10.sp)
                        }
                        AssetFolder.entries.forEach { folder ->
                            TextButton(onClick = { assetFolder = folder }) {
                                Text(if (assetFolder == folder) "• ${folder.directoryName}" else folder.directoryName, color = XedMuted, fontSize = 10.sp)
                            }
                        }
                    }
                    WorkspaceAction("Empacotar", Icons.Default.UploadFile) { selected?.let(::exportProject) }
                    WorkspaceAction("Ativar launcher", Icons.Default.Home) { selected?.let(::activateLauncher) }
                }
            }
        }

        Column(Modifier.fillMaxSize().weight(1f).background(XedBackground)) {
            // Xed-like compact action bar
            Row(
                Modifier.fillMaxWidth().height(54.dp).background(XedBackground).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { drawerOpen = !drawerOpen }) {
                    Icon(Icons.Default.Menu, null, tint = XedText)
                }
                Text(
                    selected?.name ?: "ACEngine",
                    color = XedText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.weight(1f).padding(start = 4.dp),
                )
                IconButton(onClick = { selected?.let(::runProject) }, enabled = selected != null) {
                    Icon(Icons.Default.PlayArrow, "Run", tint = if (selected != null) XedAccent else XedMuted)
                }
                IconButton(onClick = { pickZip.launch(ZIP_MIME_TYPES) }) {
                    Icon(Icons.Default.Add, "Importar projeto", tint = XedText)
                }
                IconButton(onClick = { moreMenu = true }) {
                    Icon(Icons.Default.MoreVert, null, tint = XedText)
                }
                androidx.compose.material3.DropdownMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }) {
                    androidx.compose.material3.DropdownMenuItem(text = { Text("Criar projeto") }, onClick = { moreMenu = false; createDialog = true })
                    androidx.compose.material3.DropdownMenuItem(text = { Text("Importar pasta") }, onClick = { moreMenu = false; pickFolder.launch(null) })
                    androidx.compose.material3.DropdownMenuItem(text = { Text("Configurar launcher") }, onClick = { moreMenu = false; onOpenHomeSettings() })
                }
            }
            Divider(color = XedLine)
            if (selected == null) {
                WelcomeWorkspace(
                    projectsCount = projects.size,
                    folderName = folderName,
                    zipFiles = zipFiles,
                    onCreate = { createDialog = true },
                    onImportZip = { pickZip.launch(ZIP_MIME_TYPES) },
                    onImportFolder = { pickFolder.launch(null) },
                    onImportFolderZip = { file -> importZipFrom(file.uri) },
                )
            } else {
                ProjectWorkspace(
                    project = selected!!,
                    activeDirectory = activeDirectory,
                    selectedFile = selectedFile,
                    status = status,
                    issues = issues,
                    onOpenFile = { file ->
                        selectedFile = file
                        if (file.extension.equals("xml", true)) openSourceEditor(file)
                        else status = "Asset selecionado: ${file.name}"
                    },
                    onRun = { runProject(selected!!) },
                    onValidate = { validateProject(selected!!) },
                    onExport = { exportProject(selected!!) },
                    onActivate = { activateLauncher(selected!!) },
                    onCreate = { createDialog = true },
                )
            }
        }
    }

    if (createDialog) {
        AlertDialog(
            onDismissRequest = { createDialog = false },
            containerColor = XedPanel,
            title = { Text("Novo projeto", color = XedText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    XedInput(name, { name = it }, "Nome")
                    XedInput(description, { description = it }, "Descrição")
                    XedInput(developer, { developer = it }, "Desenvolvedor")
                    XedInput(version, { version = it }, "Versão")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isBlank()) status = "Informe o nome do projeto"
                    else runCatching { factory.create(projectsDirectory, name, description, developer, version) }
                        .onSuccess { showImported(it, "Projeto criado: ${it.name}"); createDialog = false }
                        .onFailure { status = "Erro ao criar: ${it.message}" }
                }) { Text("Criar", color = XedAccent) }
            },
            dismissButton = { TextButton(onClick = { createDialog = false }) { Text("Cancelar", color = XedMuted) } },
        )
    }
    agslPending?.let { project ->
        AlertDialog(
            onDismissRequest = { agslPending = null },
            containerColor = XedPanel,
            title = { Text("Shader AGSL", color = XedText) },
            text = { Text(agslMessage(project), color = XedText) },
            confirmButton = {
                TextButton(onClick = {
                    previewDirectory = project.directory
                    preview = project.screen
                    agslPending = null
                }) { Text("Continuar", color = XedAccent) }
            },
            dismissButton = { TextButton(onClick = { agslPending = null }) { Text("Cancelar", color = XedMuted) } },
        )
    }
}

@Composable
private fun RailItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.width(52.dp).background(if (active) Color(0xFF343747) else Color.Transparent)
            .clickable(onClick = onClick).padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = if (active) XedAccent else XedMuted, modifier = Modifier.size(21.dp))
        Text(label, color = if (active) XedText else XedMuted, fontSize = 9.sp)
    }
}

@Composable
private fun FileTreeSection(title: String, directory: File, source: Boolean, onOpen: (File) -> Unit) {
    var expanded by remember(directory.absolutePath) { mutableStateOf(true) }
    Column(Modifier.padding(start = 10.dp, top = 3.dp, bottom = 3.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(vertical = 5.dp, horizontal = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (expanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                null, tint = XedMuted, modifier = Modifier.size(17.dp),
            )
            Icon(if (source) Icons.Default.Code else Icons.Default.Folder, null, tint = XedMuted, modifier = Modifier.size(15.dp))
            Text(title, color = XedText, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
        }
        if (expanded) {
            treeFiles(directory).forEach { file ->
                Row(
                    Modifier.fillMaxWidth().clickable { onOpen(file) }
                        .padding(start = 28.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        if (file.extension.lowercase() in listOf("png", "jpg", "jpeg", "webp")) Icons.Default.Image else Icons.Default.Code,
                        null, tint = XedMuted, modifier = Modifier.size(14.dp),
                    )
                    Text(
                        file.name, color = XedText, fontSize = 12.sp, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkspaceAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 7.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = XedMuted, modifier = Modifier.size(17.dp))
        Text(label, color = XedText, fontSize = 12.sp, modifier = Modifier.padding(start = 10.dp))
    }
}

@Composable
private fun WelcomeWorkspace(
    projectsCount: Int,
    folderName: String?,
    zipFiles: List<DocumentFile>,
    onCreate: () -> Unit,
    onImportZip: () -> Unit,
    onImportFolder: () -> Unit,
    onImportFolderZip: (DocumentFile) -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Default.Code, null, tint = XedAccent, modifier = Modifier.size(48.dp))
        Text("ACEngine", color = XedText, fontSize = 25.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 15.dp))
        Text("Android customization workspace", color = XedMuted, fontSize = 13.sp, modifier = Modifier.padding(top = 5.dp))
        Spacer(Modifier.height(24.dp))
        Text("$projectsCount projetos no workspace", color = XedMuted, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 20.dp)) {
            Button(onClick = onCreate) { Text("Novo projeto") }
            TextButton(onClick = onImportZip) { Text("Importar ZIP", color = XedAccent) }
        }
        TextButton(onClick = onImportFolder) { Text("Selecionar pasta: ${folderName ?: "nenhuma"}", color = XedMuted) }
        if (zipFiles.isNotEmpty()) {
            Text("ZIPs encontrados na pasta selecionada", color = XedMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 16.dp))
            zipFiles.take(5).forEach { file ->
                TextButton(onClick = { onImportFolderZip(file) }) {
                    Text("Importar ${file.name.orEmpty()}", color = XedAccent)
                }
            }
        }
    }
}

@Composable
private fun ProjectWorkspace(
    project: File,
    activeDirectory: File?,
    selectedFile: File?,
    status: String?,
    issues: List<ProjectIssue>,
    onOpenFile: (File) -> Unit,
    onRun: () -> Unit,
    onValidate: () -> Unit,
    onExport: () -> Unit,
    onActivate: () -> Unit,
    onCreate: () -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(project.name, color = XedText, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Text(if (project == activeDirectory) "Launcher ativo" else "Projeto local", color = XedMuted, fontSize = 12.sp)
            }
            Button(onClick = onRun) {
                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(17.dp))
                Text(" Run")
            }
        }
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onValidate) { Text("Validar", color = XedAccent) }
            TextButton(onClick = onExport) { Text("Empacotar", color = XedAccent) }
            TextButton(onClick = onActivate) { Text("Ativar launcher", color = XedAccent) }
        }
        Divider(color = XedLine, modifier = Modifier.padding(vertical = 12.dp))
        Text("OPEN EDITORS", color = XedMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        if (selectedFile != null) Text(selectedFile.name, color = XedText, fontSize = 13.sp)
        Text("PROJECT FILES", color = XedMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
        treeFiles(File(project, ProjectLayout.SOURCE_DIR)).forEach { file ->
            FileRow(file, onOpenFile)
        }
        treeFiles(File(project, "assets")).forEach { file -> FileRow(file, onOpenFile) }
        treeFiles(File(project, "fonts")).forEach { file -> FileRow(file, onOpenFile) }
        treeFiles(File(project, "icons")).forEach { file -> FileRow(file, onOpenFile) }
        status?.let {
            Text(it, color = XedAccent, fontSize = 12.sp, modifier = Modifier.padding(top = 15.dp))
        }
        issues.forEach { issue ->
            Text(issue.describe(), color = Color(0xFFFF8A9A), fontSize = 12.sp, modifier = Modifier.padding(top = 5.dp))
        }
        if (issues.isNotEmpty()) {
            TextButton(onClick = onCreate) { Text("Criar outro projeto", color = XedAccent) }
        }
    }
}

@Composable
private fun FileRow(file: File, onOpen: (File) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onOpen(file) }.padding(vertical = 9.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (file.extension.lowercase() in listOf("png", "jpg", "jpeg", "webp")) Icons.Default.Image else Icons.Default.Code,
            null, tint = XedMuted, modifier = Modifier.size(17.dp),
        )
        Text(file.name, color = XedText, fontSize = 13.sp, modifier = Modifier.padding(start = 10.dp))
        Spacer(Modifier.weight(1f))
        Text(file.extension.uppercase(), color = XedMuted, fontSize = 9.sp)
    }
}

@Composable
private fun XedInput(value: String, onValueChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange, label = { Text(label) },
        singleLine = label != "Descrição", modifier = Modifier.fillMaxWidth(),
    )
}

private fun listProjects(directory: File): List<File> =
    directory.listFiles { file -> file.isDirectory }?.sortedBy { it.name }.orEmpty()

private fun treeFiles(directory: File): List<File> {
    if (!directory.exists()) return emptyList()
    return directory.walkTopDown().filter { it.isFile }.sortedBy { it.relativeTo(directory).path }.toList()
}

private fun agslMessage(project: LoadedProject): String =
    "Seu dispositivo está no Android ${Build.VERSION.RELEASE}. " +
        "O projeto ${project.manifest.name} usa AGSL, disponível a partir do Android 13. " +
        "Você pode continuar, mas alguns elementos podem não ser exibidos corretamente."
