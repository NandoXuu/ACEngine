package com.cengine.ide.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.cengine.ide.action.EngineAction

fun Context.performAction(source: String) {
    when (val action = EngineAction.parse(source) ?: return) {
        is EngineAction.OpenApp -> openApp(action.packageName)
        is EngineAction.OpenUrl -> openUrl(action.url)
    }
}

fun Context.openApp(packageName: String) {
    runCatching {
        packageManager.getLaunchIntentForPackage(packageName)?.let { intent -> startActivity(intent) }
    }
}

fun Context.openUrl(url: String) {
    runCatching {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}
