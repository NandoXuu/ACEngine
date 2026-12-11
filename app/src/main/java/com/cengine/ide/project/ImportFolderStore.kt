package com.cengine.ide.project

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

class ImportFolderStore(private val context: Context) {

    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun rememberFolder(folder: Uri) {
        context.contentResolver.takePersistableUriPermission(folder, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        preferences.edit().putString(KEY_FOLDER, folder.toString()).apply()
    }

    fun folderName(): String? = document()?.name

    fun zipFiles(): List<DocumentFile> =
        (document()?.listFiles()
            ?.filter { file -> file.isFile && file.name?.endsWith(".zip", ignoreCase = true) == true }
            ?.sortedBy { file -> file.name.orEmpty() }) ?: emptyList()

    private fun document(): DocumentFile? =
        preferences.getString(KEY_FOLDER, null)
            ?.let { value -> DocumentFile.fromTreeUri(context, Uri.parse(value)) }

    private companion object {
        const val PREFERENCES_NAME = "cengine_imports"
        const val KEY_FOLDER = "import_folder"
    }
}
