package com.cengine.ide.project

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import com.cengine.ide.model.ProjectLayout
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipInputStream

enum class AssetFolder(val directoryName: String) {
    ASSETS("assets"),
    ICONS("icons"),
    FONTS("fonts"),
}

class SafImporter(private val contentResolver: ContentResolver) {

    fun displayName(source: Uri): String =
        contentResolver.query(source, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            ?: source.lastPathSegment?.substringAfterLast('/')
            ?: "arquivo"

    fun extractProject(source: Uri, projectsDirectory: File, stagingRoot: File): File {
        val staging = File(stagingRoot, "import-${System.nanoTime()}").apply { mkdirs() }
        try {
            extractZip(source, staging)
            val manifest = findManifest(staging)
                ?: throw IllegalArgumentException("manifest.json não encontrado no zip")
            val target = uniqueChild(projectsDirectory, projectName(manifest, displayName(source)))
            manifest.parentFile.copyRecursively(target)
            return target
        } finally {
            staging.deleteRecursively()
        }
    }

    fun importAsset(source: Uri, projectDirectory: File, folder: AssetFolder?): File {
        val name = displayName(source)
        val destination = File(projectDirectory, (folder ?: folderFor(name)).directoryName).apply { mkdirs() }
        val target = uniqueChild(destination, sanitizeFileName(name))
        contentResolver.openInputStream(source)?.use { stream ->
            target.outputStream().use { output -> stream.copyTo(output) }
        } ?: throw IllegalArgumentException("não foi possível abrir $name")
        return target
    }

    private fun folderFor(name: String): AssetFolder =
        if (name.substringAfterLast('.', "").lowercase() in FONT_EXTENSIONS) AssetFolder.FONTS else AssetFolder.ASSETS

    private fun extractZip(source: Uri, destination: File) {
        val root = destination.canonicalFile
        contentResolver.openInputStream(source)?.use { stream ->
            ZipInputStream(stream).use { zip ->
                generateSequence { zip.nextEntry }.forEach { entry ->
                    val target = File(root, entry.name).canonicalFile
                    require(target == root || target.path.startsWith(root.path + File.separator)) {
                        "entrada insegura no zip: ${entry.name}"
                    }
                    if (target != root) {
                        if (entry.isDirectory) {
                            target.mkdirs()
                        } else {
                            target.parentFile?.mkdirs()
                            target.outputStream().use { output -> zip.copyTo(output) }
                        }
                    }
                    zip.closeEntry()
                }
            }
        } ?: throw IllegalArgumentException("não foi possível abrir o arquivo")
    }

    private fun findManifest(staging: File): File? =
        staging.walkTopDown()
            .maxDepth(2)
            .firstOrNull { file -> file.isFile && file.name == ProjectLayout.MANIFEST_FILE }

    private fun projectName(manifest: File, displayName: String): String {
        val declared = runCatching { JSONObject(manifest.readText()).optString("name") }.getOrDefault("")
        val raw = declared.ifBlank { displayName.substringBeforeLast('.') }
        return sanitizeFileName(raw).ifBlank { "projeto" }
    }

    private companion object {
        val FONT_EXTENSIONS = setOf("ttf", "otf")
    }
}

private fun sanitizeFileName(name: String): String =
    name.trim().replace(Regex("""[\\/:*?"<>|\s]+"""), "_")

private fun uniqueChild(directory: File, name: String): File {
    val first = File(directory, name)
    if (!first.exists()) return first
    val base = name.substringBeforeLast('.', name)
    val extension = if (name.contains('.')) ".${name.substringAfterLast('.')}" else ""
    var index = 2
    while (true) {
        val candidate = File(directory, "${base}_$index$extension")
        if (!candidate.exists()) return candidate
        index++
    }
}
