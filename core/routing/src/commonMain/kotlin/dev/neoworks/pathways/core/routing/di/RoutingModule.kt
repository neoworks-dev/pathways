package dev.neoworks.pathways.core.routing.di

import org.koin.core.module.Module
import org.koin.dsl.module

/** Binds [dev.neoworks.pathways.core.routing.RoutingEngine] for the platform. */
val routingModule: Module =
    module {
        // TODO(navigation): bind GraphHopper on Android, the unsupported engine on iOS.
    }
