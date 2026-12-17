package dev.neoworks.pathways.core.database.di

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import dev.neoworks.pathways.core.common.AppDispatchers
import dev.neoworks.pathways.core.database.InstalledRegionStore
import dev.neoworks.pathways.core.database.PathwaysDatabase
import dev.neoworks.pathways.core.database.RoomInstalledRegionStore
import dev.neoworks.pathways.core.database.databaseBuilder
import org.koin.core.module.Module
import org.koin.dsl.module

/** The app's own database: installed regions and their state. Binds [InstalledRegionStore]. */
val databaseModule: Module =
    module {
        single<PathwaysDatabase> {
            databaseBuilder()
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(get<AppDispatchers>().io)
                .build()
        }
        single<InstalledRegionStore> { RoomInstalledRegionStore(get<PathwaysDatabase>().installedRegions()) }
    }
