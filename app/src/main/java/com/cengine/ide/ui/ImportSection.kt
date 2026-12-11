package com.cengine.ide.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import com.cengine.ide.project.AssetFolder

@Composable
fun ImportSection(
    folderName: String?,
    zipFiles: List<DocumentFile>,
    projectSelected: Boolean,
    assetFolder: AssetFolder?,
    onAssetFolderChange: (AssetFolder?) -> Unit,
    onPickZip: () -> Unit,
    onPickFolder: () -> Unit,
    onImportFolderZip: (DocumentFile) -> Unit,
    onPickAssets: () -> Unit,
) {
    Text("Importar", style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onPickZip) { Text("Zip") }
        Button(onClick = onPickFolder) { Text("Pasta") }
    }
    if (folderName != null) {
        Text("Pasta: $folderName", style = MaterialTheme.typography.bodySmall)
        if (zipFiles.isEmpty()) {
            Text("Nenhum .zip nesta pasta")
        }
        zipFiles.forEach { file ->
            TextButton(onClick = { onImportFolderZip(file) }) {
                Text("Importar ${file.name.orEmpty()}")
            }
        }
    }
    if (projectSelected) {
        Text("Assets do projeto", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FolderChip(label = "auto", selected = assetFolder == null) { onAssetFolderChange(null) }
            AssetFolder.entries.forEach { folder ->
                FolderChip(label = folder.directoryName, selected = assetFolder == folder) {
                    onAssetFolderChange(folder)
                }
            }
        }
        Button(onClick = onPickAssets) { Text("Importar assets") }
    }
}

@Composable
private fun FolderChip(label: String, selected: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(if (selected) "• $label" else label)
    }
}
