package com.cengine.ide.model

import java.io.File

data class UiNode(
    val tag: String,
    val attributes: Map<String, String>,
    val children: List<UiNode>,
    val text: String,
    val file: String,
    val line: Int,
) {
    fun descendants(): Sequence<UiNode> = sequence {
        yield(this@UiNode)
        children.forEach { child -> yieldAll(child.descendants()) }
    }
}

data class ProjectManifest(
    val id: String,
    val name: String,
    val description: String,
    val developer: String,
    val version: String,
    val entry: String,
)

data class ProjectIssue(
    val file: String,
    val line: Int,
    val message: String,
) {
    fun describe(): String = if (line > 0) "$file:$line  $message" else "$file  $message"
}

data class LoadedProject(
    val directory: File,
    val manifest: ProjectManifest,
    val screen: UiNode,
)

object ProjectLayout {
    const val MANIFEST_FILE = "manifest.json"
    const val SOURCE_DIR = "src"
    const val DEFAULT_ENTRY = "main.xml"
    const val MIN_API = 29
    val ASSET_DIRECTORIES = listOf("assets", "fonts", "icons")
}
