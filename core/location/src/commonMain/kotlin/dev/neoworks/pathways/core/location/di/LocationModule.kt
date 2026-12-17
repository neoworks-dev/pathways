package dev.neoworks.pathways.core.location.di

import org.koin.core.module.Module
import org.koin.dsl.module

/** Binds [dev.neoworks.pathways.core.location.LocationProvider] for the platform. */
val locationModule: Module =
    module {
        includes(platformLocationModule)
    }

/** The platform's `LocationProvider`: the Android `LocationManager` or iOS `CLLocationManager`. */
internal expect val platformLocationModule: Module
