package dev.neoworks.pathways.android

import android.app.Application
import dev.neoworks.pathways.di.androidPlatformModule
import dev.neoworks.pathways.di.initKoin
import org.koin.android.ext.koin.androidContext

class PathwaysApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin(androidPlatformModule(this)) {
            androidContext(this@PathwaysApplication)
        }
    }
}
