package com.cengine.ide.validation

import com.cengine.ide.action.EngineAction
import android.os.Build
import android.graphics.RuntimeShader
import com.cengine.ide.model.ProjectIssue
import com.cengine.ide.model.UiNode

class ProjectValidator {

    fun validate(screen: UiNode, assetExists: (String) -> Boolean): List<ProjectIssue> {
        val issues = mutableListOf<ProjectIssue>()
        if (screen.tag != ROOT_TAG) {
            issues.add(screen.issue("the root element must be <$ROOT_TAG>, found <${screen.tag}>"))
        }
        val ids = mutableSetOf<String>()
        screen.descendants().forEach { node ->
            checkTag(node, issues)
            checkStructure(node, issues)
            checkAttributes(node, issues, assetExists)
            val id = node.attributes["id"]
            if (id != null && !ids.add(id)) {
                issues.add(node.issue("duplicate id \"$id\""))
            }
        }
        return issues
    }

    private fun checkTag(node: UiNode, issues: MutableList<ProjectIssue>) {
        if (node.tag !in KNOWN_TAGS) {
            issues.add(node.issue("unknown tag <${node.tag}>"))
        }
    }

    private fun checkStructure(node: UiNode, issues: MutableList<ProjectIssue>) {
        node.children.forEach { child ->
            when {
                child.tag == ROOT_TAG -> issues.add(child.issue("<$ROOT_TAG> can only be the root element"))
                node.tag == SHADER_TAG -> issues.add(child.issue("<$SHADER_TAG> cannot contain elements"))
                node.tag in LEAF_TAGS && child.tag != SHADER_TAG ->
                    issues.add(child.issue("<${node.tag}> can only contain <$SHADER_TAG>, found <${child.tag}>"))
            }
        }
    }

    private fun checkAttributes(
        node: UiNode,
        issues: MutableList<ProjectIssue>,
        assetExists: (String) -> Boolean,
    ) {
        REQUIRED_ATTRIBUTES[node.tag].orEmpty().forEach { key ->
            if (key !in node.attributes) {
                issues.add(node.issue("<${node.tag}> requires attribute \"$key\""))
            }
        }
        if (node.tag == SHADER_TAG) {
            checkShader(node, issues)
        }
        node.attributes.forEach { (key, value) ->
            if (!value.startsWith("{")) {
                checkValue(node, key, value, issues, assetExists)
            }
        }
    }

    private fun checkShader(node: UiNode, issues: MutableList<ProjectIssue>) {
        val language = node.attributes["language"]
        if (language != null && language != "AGSL") {
            issues.add(node.issue("<Shader> language must be \"AGSL\""))
        }
        if (!SHADER_ENTRY.containsMatchIn(node.text)) {
            issues.add(node.issue("shader must define half4 main(float2 coord)"))
        } else if (Build.VERSION.SDK_INT >= 33) {
            runCatching { RuntimeShader(node.text) }.onFailure { error ->
                issues.add(node.issue("AGSL compilation failed: ${error.message ?: "invalid shader"}"))
            }
        }
    }

    private fun checkValue(
        node: UiNode,
        key: String,
        value: String,
        issues: MutableList<ProjectIssue>,
        assetExists: (String) -> Boolean,
    ) {
        val isColor = key == "color" || key.endsWith("Color")
        val isDimension = key in DIMENSION_KEYS || key.startsWith("margin") || key.startsWith("padding")
        val isAsset = key in ASSET_KEYS && !value.startsWith("system.")
        val isAction = key == "onClick"
        val isOpacity = key == "opacity"
        when {
            isOpacity && (value.toFloatOrNull() == null || value.toFloat() !in 0f..1f) ->
                issues.add(node.issue("opacity must be a number between 0.0 and 1.0"))
            isColor && !COLOR.matches(value) -> issues.add(node.issue("invalid color \"$value\""))
            isDimension && !DIMENSION.matches(value) ->
                issues.add(node.issue("invalid dimension \"$value\" for \"$key\""))
            isAsset && !assetExists(value) -> issues.add(node.issue("file not found: \"$value\""))
            isAction && EngineAction.parse(value) == null ->
                issues.add(node.issue("unsupported action \"$value\"; use system.openApp('package') or system.openUrl('https://...')"))
        }
    }

    private companion object {
        const val ROOT_TAG = "Screen"
        const val SHADER_TAG = "Shader"
        val KNOWN_TAGS = setOf(
            "Screen", "Variables", "Var", "LauncherConfig", "Typography", "AppIconStyle",
            "DynamicWallpaper", "PageWallpaper", "Gestures", "OnSwipe", "Sensors", "Gyroscope",
            "Accelerometer", "HomePager", "Page", "HomeGrid", "Widget", "Folder", "App",
            "AppSlot", "AppDrawer", "DrawerFilterBar", "SearchBar", "UnlockGesture",
            "Notifications", "NotificationTemplate", "Image", "BackdropBlur", "Shader",
            "Text", "Label", "Clock", "Button", "Row", "Column", "Import", "Fragment",
            "Limit", "AllowedSchemes", "EngineSecurity", "SearchBar"
        )
        val LEAF_TAGS = setOf("Text", "Clock", "Button")
        val REQUIRED_ATTRIBUTES = mapOf(
            "Text" to listOf("value"),
            "Button" to listOf("text"),
            "Shader" to listOf("language"),
        )
        val DIMENSION_KEYS = setOf("size", "width", "height", "spacing", "cornerRadius", "radius", "threshold", "intensity", "smoothness")
        val ASSET_KEYS = setOf("font", "source", "wallpaperSrc")
        val COLOR = Regex("#(?:[0-9A-Fa-f]{3,4}|[0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})")
        val DIMENSION = Regex("\\d+(?:\\.\\d+)?(?:dp|sp|%)")
        val SHADER_ENTRY = Regex("half4\\s+main\\s*\\(")
    }
}

private fun UiNode.issue(message: String) = ProjectIssue(file, line, message)
