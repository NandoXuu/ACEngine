package com.cengine.ide

import android.app.Application
import com.cengine.ide.editor.TextMateSetup

class EngineApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        TextMateSetup.initialize(this)
    }
}
