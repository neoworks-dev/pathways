package dev.neoworks.pathways.core.routing.di

import dev.neoworks.pathways.core.routing.GraphHopperRoutingEngine
import dev.neoworks.pathways.core.routing.RoutingEngine
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual fun platformRoutingModule(): Module = module {
    single<RoutingEngine> { GraphHopperRoutingEngine(regions = get(), dispatchers = get()) }
}
