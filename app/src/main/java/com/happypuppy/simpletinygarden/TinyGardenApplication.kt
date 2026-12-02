package com.happypuppy.simpletinygarden

import android.app.Application
import com.happypuppy.simpletinygarden.di.appModules
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.GlobalContext.startKoin
import org.koin.core.logger.Level

/** Application entry point initializing Koin dependency injection. */
class TinyGardenApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@TinyGardenApplication)
            androidLogger(if (BuildConfig.DEBUG) Level.DEBUG else Level.NONE)
            modules(appModules)
        }
    }
}
