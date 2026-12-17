package dev.neoworks.pathways.core.search.di

import dev.neoworks.pathways.core.search.PlaceSearch
import dev.neoworks.pathways.core.search.SearchIndexes
import dev.neoworks.pathways.core.search.SqlitePlaceSearch
import org.koin.core.module.Module
import org.koin.dsl.module

/** Binds [PlaceSearch]; needs `InstalledRegionRepository` and `AppDispatchers` from other modules. */
val searchModule: Module =
    module {
        single { SearchIndexes(installedRegions = get()) }
        single<PlaceSearch> { SqlitePlaceSearch(indexes = get(), dispatchers = get()) }
    }
