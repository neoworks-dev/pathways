package dev.neoworks.pathways.core.search.di

import org.koin.core.module.Module
import org.koin.dsl.module

/** Binds [dev.neoworks.pathways.core.search.PlaceSearch]. */
val searchModule: Module =
    module {
        // TODO(search): bind the SQLite FTS implementation.
    }
