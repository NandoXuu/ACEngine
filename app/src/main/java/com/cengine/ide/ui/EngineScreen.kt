package com.cengine.ide.ui

import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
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

private val ZIP_MIME_TYPES = arrayOf(
    "application/zip",
    "application/x-zip-compressed",
    "application/octet-stream",
)

private val ASSET_MIME_TYPES = arrayOf(
    "image/*",
    "font/*",
    "application/x-font-ttf",
    "application/x-font-otf",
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
    var selected by remember { mutableStateOf<File?>(null) }
    var activeDirectory by remember { mutableStateOf(store.activeDirectory()) }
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

    val roleRequest = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { _ ->
        status = if (LaunchGate.isDefaultHome(context)) {
            "Projeto ativo como launcher"
        } else {
            "O launcher não foi definido como padrão"
        }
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
        val roleIntent = LaunchGate.homeRoleIntent(context)
        if (roleIntent != null) {
            roleRequest.launch(roleIntent)
        } else if (LaunchGate.isDefaultHome(context)) {
            status = "Projeto ativo como launcher"
        } else {
            status = "Defina o launcher nas configurações"
            context.startActivity(LaunchGate.homeSettingsIntent())
        }
    }

    fun exportProject(directory: File) {
        runCatching { packager.export(directory, exportsDirectory) }
            .onSuccess { archive -> status = "Pacote gerado: ${archive.absolutePath}" }
            .onFailure { error -> status = "Erro ao empacotar: ${error.message}" }
    }

    fun showImported(directory: File, message: String) {
        projects = listProjects(projectsDirectory)
        selected = directory
        issues = loader.load(directory).issues
        status = message
    }

    fun importZipFrom(source: Uri) {
        runCatching { importer.extractProject(source, projectsDirectory, context.cacheDir) }
            .onSuccess { created -> showImported(created, "Projeto importado: ${created.name}") }
            .onFailure { error -> status = "Erro ao importar zip: ${error.message}" }
    }

    fun importAssetsTo(directory: File, uris: List<Uri>) {
        var imported = 0
        val errors = mutableListOf<String>()
        uris.forEach { uri ->
            runCatching { importer.importAsset(uri, directory, assetFolder) }
                .onSuccess { imported++ }
                .onFailure { error -> errors.add(error.message ?: "erro desconhecido") }
        }
        issues = loader.load(directory).issues
        status = if (errors.isEmpty()) {
            "Assets importados: $imported"
        } else {
            "Assets importados: $imported · falhas: ${errors.joinToString()}"
        }
    }

    val pickZip = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importZipFrom(uri)
    }

    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching { importFolders.rememberFolder(uri) }
                .onSuccess {
                    folderName = importFolders.folderName()
                    zipFiles = importFolders.zipFiles()
                    status = "Pasta selecionada"
                }
                .onFailure { error -> status = "Não foi possível acessar a pasta: ${error.message}" }
        }
    }

    val pickAssets = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val directory = selected
        if (directory != null && uris.isNotEmpty()) importAssetsTo(directory, uris)
    }

    val previewScreen = preview
    if (previewScreen != null) {
        PreviewScreen(
            screen = previewScreen,
            projectDirectory = previewDirectory,
            onAction = { action -> context.performAction(action) },
            onClose = { preview = null; previewDirectory = null },
        )
        return
    }

    val editingFile = editing
    if (editingFile != null) {
        SourceEditor(file = editingFile) { saved ->
            editing = null
            status = if (saved) "Arquivo salvo: ${editingFile.name}" else "Não foi possível salvar"
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("AndroidCEngine", style = MaterialTheme.typography.headlineMedium)
        Text("Launcher ativo: ${activeDirectory?.name ?: "nenhum"}")

        ImportSection(
            folderName = folderName,
            zipFiles = zipFiles,
            projectSelected = selected != null,
            assetFolder = assetFolder,
            onAssetFolderChange = { folder -> assetFolder = folder },
            onPickZip = { pickZip.launch(ZIP_MIME_TYPES) },
            onPickFolder = { pickFolder.launch(null) },
            onImportFolderZip = { file -> importZipFrom(file.uri) },
            onPickAssets = { pickAssets.launch(ASSET_MIME_TYPES) },
        )

        Text("Novo projeto", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nome") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Descrição") },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = developer,
            onValueChange = { developer = it },
            label = { Text("Desenvolvedor") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = version,
            onValueChange = { version = it },
            label = { Text("Versão") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = {
                if (name.isBlank()) {
                    status = "Informe o nome do projeto"
                } else {
                    runCatching {
                        factory.create(projectsDirectory, name, description, developer, version)
                    }.onSuccess { created ->
                        showImported(created, "Projeto criado: ${created.name}")
                    }.onFailure { error ->
                        status = "Erro ao criar: ${error.message}"
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Criar projeto") }

        Text("Projetos", style = MaterialTheme.typography.titleMedium)
        if (projects.isEmpty()) {
            Text("Nenhum projeto ainda")
        }
        projects.forEach { directory ->
            TextButton(onClick = {
                selected = directory
                issues = emptyList()
                status = null
            }) {
                Text(if (directory == selected) "▶ ${directory.name}" else directory.name)
            }
        }

        selected?.let { directory ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { validateProject(directory) }) { Text("Validar") }
                Button(onClick = { runProject(directory) }) { Text("Run") }
                Button(onClick = { exportProject(directory) }) { Text("Empacotar") }
            }
            Button(onClick = { activateLauncher(directory) }, modifier = Modifier.fillMaxWidth()) {
                Text("Ativar como launcher")
            }
            Text("Arquivos", style = MaterialTheme.typography.titleSmall)
            sourceFiles(directory).forEach { file ->
                TextButton(onClick = { editing = file }) { Text("Editar ${file.name}") }
            }
        }

        status?.let { message -> Text(message) }
        issues.forEach { issue ->
            Text(issue.describe(), color = MaterialTheme.colorScheme.error)
        }
        if (issues.isNotEmpty()) {
            Button(onClick = onOpenHomeSettings, modifier = Modifier.fillMaxWidth()) {
                Text("Escolher launcher padrão")
            }
        }
    }

    agslPending?.let { project ->
        AlertDialog(
            onDismissRequest = { agslPending = null },
            text = { Text(agslMessage(project)) },
            confirmButton = {
                TextButton(onClick = {
                    preview = project.screen
                    agslPending = null
                }) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { agslPending = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun PreviewScreen(screen: UiNode, projectDirectory: File?, onAction: (String) -> Unit, onClose: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        ScreenPreview(screen = screen, modifier = Modifier.fillMaxSize(), projectDirectory = projectDirectory, onAction = onAction)
        Button(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(24.dp),
        ) { Text("Fechar preview") }
    }
}

private fun listProjects(directory: File): List<File> =
    directory.listFiles { file -> file.isDirectory }?.sortedBy { it.name }.orEmpty()

private fun sourceFiles(directory: File): List<File> =
    File(directory, ProjectLayout.SOURCE_DIR)
        .listFiles { file -> file.isFile && file.extension == "xml" }
        ?.sortedBy { it.name }
        .orEmpty()

private fun agslMessage(project: LoadedProject): String =
    "Your device version is \"Android ${Build.VERSION.RELEASE}\"; " +
        "the \"${project.manifest.name}\" app is not compatible.\n\n" +
        "Reason :\nUses shaders AGSL (Android 13+)\n\n" +
        "You can continue using the application, but some elements may fail when applied, " +
        "do you want to continue?"
