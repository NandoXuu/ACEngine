package com.cengine.ide.launcher

import android.content.Context
import android.content.Intent

data class LaunchableApp(
    val label: String,
    val packageName: String,
)

fun loadLaunchableApps(context: Context): List<LaunchableApp> {
    val packageManager = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return packageManager.queryIntentActivities(intent, 0)
        .map { info -> LaunchableApp(info.loadLabel(packageManager).toString(), info.activityInfo.packageName) }
        .filter { app -> app.packageName != context.packageName }
        .distinctBy { app -> app.packageName }
        .sortedBy { app -> app.label.lowercase() }
}
