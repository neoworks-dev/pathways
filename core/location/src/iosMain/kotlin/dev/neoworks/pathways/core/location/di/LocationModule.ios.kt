package dev.neoworks.pathways.core.location.di

import dev.neoworks.pathways.core.location.IosLocationProvider
import dev.neoworks.pathways.core.location.LocationProvider
import org.koin.dsl.module

internal actual val platformLocationModule = module {
    single<LocationProvider> { IosLocationProvider(dispatchers = get()) }
}
