package com.pronotes.app

import android.app.Application
import android.content.ComponentCallbacks2
import com.pronotes.app.data.MemoryTrimRegistry

class ProNotesApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        com.pronotes.app.support.CrashReporter.install(this)
        com.pronotes.app.editor.PdfColorPipeline.init(this)
        val appCtx = applicationContext
        val exec = java.util.concurrent.Executors.newSingleThreadExecutor { r ->
            Thread(r, "pronotes-cold-init").apply { isDaemon = true }
        }
        exec.execute {
            runCatching { com.pronotes.app.ui.AppIconManager.syncFromSettings(appCtx) }
        }
        exec.shutdown()
        com.pronotes.app.support.OtaPatchManager.syncAsync(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        MemoryTrimRegistry.dispatch(level)
    }

    override fun onLowMemory() {
        super.onLowMemory()
        @Suppress("DEPRECATION")
        MemoryTrimRegistry.dispatch(ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL)
    }
}
