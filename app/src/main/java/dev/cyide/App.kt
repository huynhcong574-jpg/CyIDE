package dev.cyide

import android.app.Application
import android.content.Context
import dev.cyide.crashhandler.CrashHandler
import dev.cyide.files.FilesRuntime
import dev.cyide.love2d.Love
import dev.cyide.utils.ApplicationContext

class App : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        FilesRuntime.attach(this)
    }

    override fun onCreate() {
        super.onCreate()
        ApplicationContext.init(this)
        CrashHandler.install(this)
        Love.init(this)
        FilesRuntime.init(this)
    }
}
