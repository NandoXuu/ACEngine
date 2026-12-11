package com.cengine.ide.editor

import android.app.Application
import io.github.rosemoe.sora.langs.textmate.registry.FileProviderRegistry
import io.github.rosemoe.sora.langs.textmate.registry.GrammarRegistry
import io.github.rosemoe.sora.langs.textmate.registry.ThemeRegistry
import io.github.rosemoe.sora.langs.textmate.registry.model.ThemeModel
import io.github.rosemoe.sora.langs.textmate.registry.provider.AssetsFileResolver
import org.eclipse.tm4e.core.registry.IThemeSource

object TextMateSetup {

    private const val LIGHT_THEME = "quietlight"
    private const val DARK_THEME = "darcula"
    private val THEMES = listOf(LIGHT_THEME, DARK_THEME)
    private var initialized = false

    fun initialize(application: Application) {
        if (initialized) return
        initialized = true
        FileProviderRegistry.getInstance().addFileProvider(AssetsFileResolver(application.assets))
        val themeRegistry = ThemeRegistry.getInstance()
        THEMES.forEach { themeName ->
            val path = "textmate/$themeName.json"
            val source = IThemeSource.fromInputStream(
                FileProviderRegistry.getInstance().tryGetInputStream(path),
                path,
                null,
            )
            themeRegistry.loadTheme(ThemeModel(source, themeName).apply { isDark = themeName == DARK_THEME })
        }
        GrammarRegistry.getInstance().loadGrammars("textmate/languages.json")
        themeRegistry.setTheme(LIGHT_THEME)
    }

    fun applyTheme(dark: Boolean) {
        ThemeRegistry.getInstance().setTheme(if (dark) DARK_THEME else LIGHT_THEME)
    }
}
