package com.cengine.ide.action

sealed interface EngineAction {

    data class OpenApp(val packageName: String) : EngineAction

    data class OpenUrl(val url: String) : EngineAction

    companion object {
        private val OPEN_APP = Regex("""system\.openApp\('([A-Za-z0-9_.]+)'\)""")
        private val OPEN_URL = Regex("""system\.openUrl\('(https?://[^']+)'\)""")

        fun parse(source: String): EngineAction? {
            val trimmed = source.trim()
            val appMatch = OPEN_APP.matchEntire(trimmed)
            if (appMatch != null) return OpenApp(appMatch.groupValues[1])
            val urlMatch = OPEN_URL.matchEntire(trimmed)
            if (urlMatch != null) return OpenUrl(urlMatch.groupValues[1])
            return null
        }
    }
}
