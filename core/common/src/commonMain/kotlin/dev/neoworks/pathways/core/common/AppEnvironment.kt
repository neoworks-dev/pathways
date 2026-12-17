package dev.neoworks.pathways.core.common

import kotlinx.coroutines.CoroutineDispatcher
import okio.FileSystem
import okio.Path

/** Settings that differ between builds or deployments. */
data class AppConfig(
    /** Where `catalog.json` is served; package file URLs are resolved against it. */
    val catalogUrl: String,
)

/** Where the app keeps its files; provided by each platform. */
interface AppDirectories {
    /** Persistent data: one subdirectory per installed region, named by its id. */
    val regions: Path

    /** Partial downloads; may be cleared by the system. */
    val downloads: Path

    val fileSystem: FileSystem
}

/** Injected instead of `Dispatchers.*` so tests can swap them. */
interface AppDispatchers {
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
}
