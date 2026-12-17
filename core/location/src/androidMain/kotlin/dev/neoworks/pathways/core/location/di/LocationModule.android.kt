package dev.neoworks.pathways.core.location.di

import dev.neoworks.pathways.core.location.AndroidLocationProvider
import dev.neoworks.pathways.core.location.LocationProvider
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

internal actual val platformLocationModule = module {
    single<LocationProvider> { AndroidLocationProvider(context = androidContext(), dispatchers = get()) }
}
