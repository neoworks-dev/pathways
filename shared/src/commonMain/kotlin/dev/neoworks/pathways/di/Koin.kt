package dev.neoworks.pathways.di

import dev.neoworks.pathways.core.common.AppConfig
import dev.neoworks.pathways.core.data.di.dataModule
import dev.neoworks.pathways.core.database.di.databaseModule
import dev.neoworks.pathways.core.location.di.locationModule
import dev.neoworks.pathways.core.map.di.mapModule
import dev.neoworks.pathways.core.routing.di.routingModule
import dev.neoworks.pathways.core.search.di.searchModule
import dev.neoworks.pathways.feature.map.mapFeatureModule
import dev.neoworks.pathways.feature.navigation.navigationFeatureModule
import dev.neoworks.pathways.feature.regions.regionsFeatureModule
import dev.neoworks.pathways.feature.search.searchFeatureModule
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module

/** The catalog used when the build doesn't set one. Replace with the Pathways map server once it exists. */
const val DEFAULT_CATALOG_URL = "https://maps.neoworks.dev/pathways/catalog.json"

/** Starts dependency injection. Platform shells call this once at startup. */
fun initKoin(
    platformModule: Module,
    config: AppConfig = AppConfig(catalogUrl = DEFAULT_CATALOG_URL),
    extra: KoinApplication.() -> Unit = {},
): KoinApplication = startKoin {
    extra()
    modules(
        module { single { config } },
        platformModule,
        databaseModule,
        dataModule,
        locationModule,
        mapModule,
        searchModule,
        routingModule,
        mapFeatureModule,
        regionsFeatureModule,
        searchFeatureModule,
        navigationFeatureModule,
    )
}
