package com.cengine.ide.launcher

import android.content.Context
import java.io.File

class ActiveProjectStore(context: Context) {

    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun activate(directory: File) {
        preferences.edit().putString(KEY_ACTIVE_PROJECT, directory.absolutePath).apply()
    }

    fun activeDirectory(): File? =
        preferences.getString(KEY_ACTIVE_PROJECT, null)
            ?.let { path -> File(path) }
            ?.takeIf { directory -> directory.isDirectory }

    private companion object {
        const val PREFERENCES_NAME = "cengine_launcher"
        const val KEY_ACTIVE_PROJECT = "active_project"
    }
}
