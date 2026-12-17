package dev.neoworks.pathways.core.routing.di

import org.koin.core.module.Module
import org.koin.dsl.module

/** Binds [dev.neoworks.pathways.core.routing.RoutingEngine]: GraphHopper on Android, an engine without data on iOS. */
val routingModule: Module =
    module {
        includes(platformRoutingModule())
    }

/** The platform's [dev.neoworks.pathways.core.routing.RoutingEngine] binding. */
internal expect fun platformRoutingModule(): Module
