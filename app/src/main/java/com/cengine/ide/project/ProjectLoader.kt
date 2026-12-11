package com.cengine.ide.project

import com.cengine.ide.model.LoadedProject
import com.cengine.ide.model.ProjectIssue
import com.cengine.ide.model.ProjectLayout
import com.cengine.ide.model.ProjectManifest
import com.cengine.ide.model.UiNode
import com.cengine.ide.parser.XmlScreenParser
import com.cengine.ide.validation.ProjectValidator
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParserException
import java.io.File
import java.io.IOException

data class LoadResult(
    val project: LoadedProject?,
    val issues: List<ProjectIssue>,
)

class ProjectLoader(
    private val parser: XmlScreenParser = XmlScreenParser(),
    private val validator: ProjectValidator = ProjectValidator(),
) {

    fun load(directory: File): LoadResult {
        val issues = mutableListOf<ProjectIssue>()
        val manifest = readManifest(directory, issues) ?: return LoadResult(null, issues)
        val sourceDirectory = File(directory, ProjectLayout.SOURCE_DIR)
        val entryRoot = parseSource(sourceDirectory, manifest.entry, issues) ?: return LoadResult(null, issues)
        val screen = expandImports(entryRoot, sourceDirectory, listOf(manifest.entry), issues)
        issues.addAll(validator.validate(screen) { path ->
            runCatching {
                val projectRoot = directory.canonicalFile
                val asset = File(directory, path).canonicalFile
                asset.path.startsWith(projectRoot.path + File.separator) && asset.isFile
            }.getOrDefault(false)
        })
        return LoadResult(LoadedProject(directory, manifest, screen), issues)
    }

    private fun readManifest(directory: File, issues: MutableList<ProjectIssue>): ProjectManifest? {
        val file = File(directory, ProjectLayout.MANIFEST_FILE)
        if (!file.isFile) {
            issues.add(ProjectIssue(ProjectLayout.MANIFEST_FILE, 0, "manifest.json not found"))
            return null
        }
        return try {
            val json = JSONObject(file.readText())
            ProjectManifest(
                id = json.getString("id"),
                name = json.getString("name"),
                description = json.optString("description"),
                developer = json.optString("developer"),
                version = json.getString("version"),
                entry = json.optString("entry", ProjectLayout.DEFAULT_ENTRY),
            )
        } catch (error: Exception) {
            issues.add(ProjectIssue(ProjectLayout.MANIFEST_FILE, 0, "invalid manifest: ${error.message}"))
            null
        }
    }

    private fun parseSource(
        sourceDirectory: File,
        name: String,
        issues: MutableList<ProjectIssue>,
    ): UiNode? {
        val displayName = "${ProjectLayout.SOURCE_DIR}/$name"
        val file = runCatching { File(sourceDirectory, name).canonicalFile }.getOrNull()
        val sourceRoot = runCatching { sourceDirectory.canonicalFile }.getOrNull()
        if (file == null || sourceRoot == null ||
            !(file.path.startsWith(sourceRoot.path + File.separator)) || !file.isFile) {
            issues.add(ProjectIssue(displayName, 0, "file not found"))
            return null
        }
        return try {
            parser.parse(file.readText(), displayName)
        } catch (error: XmlPullParserException) {
            issues.add(ProjectIssue(displayName, error.lineNumber, error.message ?: "malformed XML"))
            null
        } catch (error: IOException) {
            issues.add(ProjectIssue(displayName, 0, "cannot read file: ${error.message}"))
            null
        }
    }

    private fun expandImports(
        node: UiNode,
        sourceDirectory: File,
        chain: List<String>,
        issues: MutableList<ProjectIssue>,
    ): UiNode {
        val children = node.children.flatMap { child ->
            if (child.tag == IMPORT_TAG) {
                importChildren(child, sourceDirectory, chain, issues)
            } else {
                listOf(expandImports(child, sourceDirectory, chain, issues))
            }
        }
        return node.copy(children = children)
    }

    private fun importChildren(
        importNode: UiNode,
        sourceDirectory: File,
        chain: List<String>,
        issues: MutableList<ProjectIssue>,
    ): List<UiNode> {
        val target = importNode.attributes["src"]
        if (target == null) {
            issues.add(ProjectIssue(importNode.file, importNode.line, "<Import> requires attribute \"src\""))
            return emptyList()
        }
        if (target in chain) {
            issues.add(ProjectIssue(importNode.file, importNode.line, "circular import of \"$target\""))
            return emptyList()
        }
        val root = parseSource(sourceDirectory, target, issues) ?: return emptyList()
        return expandImports(root, sourceDirectory, chain + target, issues).children
    }

    private companion object {
        const val IMPORT_TAG = "Import"
    }
}
