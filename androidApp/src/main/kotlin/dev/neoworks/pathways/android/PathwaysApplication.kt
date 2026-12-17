package dev.neoworks.pathways.android

import android.app.Application
import dev.neoworks.pathways.core.common.AppConfig
import dev.neoworks.pathways.di.DEFAULT_CATALOG_URL
import dev.neoworks.pathways.di.androidPlatformModule
import dev.neoworks.pathways.di.initKoin
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.koin.workManagerFactory

class PathwaysApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin(
            platformModule = androidPlatformModule(this),
            config = AppConfig(catalogUrl = BuildConfig.CATALOG_URL.ifBlank { DEFAULT_CATALOG_URL }),
        ) {
            androidContext(this@PathwaysApplication)
            // Lets WorkManager create the region download worker with its dependencies from Koin.
            workManagerFactory()
        }
    }
}
