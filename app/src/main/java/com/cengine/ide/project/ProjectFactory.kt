package com.cengine.ide.project

import com.cengine.ide.model.ProjectLayout
import org.json.JSONObject
import java.io.File
import java.util.UUID

class ProjectFactory {

    fun create(
        parentDirectory: File,
        name: String,
        description: String,
        developer: String,
        version: String,
    ): File {
        require(name.isNotBlank()) { "project name is required" }
        val directory = File(parentDirectory, name.trim().replace(Regex("\\s+"), "_"))
        require(!directory.exists()) { "project folder already exists" }
        (listOf(ProjectLayout.SOURCE_DIR) + ProjectLayout.ASSET_DIRECTORIES).forEach { folder ->
            File(directory, folder).mkdirs()
        }
        val manifest = JSONObject()
            .put("id", UUID.randomUUID().toString())
            .put("name", name.trim())
            .put("description", description.trim())
            .put("developer", developer.trim())
            .put("version", version.trim())
            .put("entry", ProjectLayout.DEFAULT_ENTRY)
            .put("minApi", ProjectLayout.MIN_API)
        File(directory, ProjectLayout.MANIFEST_FILE).writeText(manifest.toString(2))
        File(directory, "${ProjectLayout.SOURCE_DIR}/${ProjectLayout.DEFAULT_ENTRY}").writeText(MAIN_TEMPLATE)
        File(directory, "${ProjectLayout.SOURCE_DIR}/widgets.xml").writeText(WIDGETS_TEMPLATE)
        return directory
    }

    private companion object {
        val MAIN_TEMPLATE = """
            <Screen>
                <Import src="widgets.xml" />
                <Text value="Olá, são {time}" size="28sp" color="#FFFFFF" />
                <Clock format="HH:mm" size="64sp" color="#FFFFFF" />
                <Button text="Abrir site" width="150dp" height="60dp" onClick="system.openUrl('https://example.com')" />
            </Screen>
        """.trimIndent()

        val WIDGETS_TEMPLATE = """
            <Fragment>
                <Text value="Bem-vindo de volta" size="14sp" color="#CCFFFFFF" />
            </Fragment>
        """.trimIndent()
    }
}
