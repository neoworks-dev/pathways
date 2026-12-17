package dev.neoworks.pathways.core.map.di

import dev.neoworks.pathways.core.map.style.BundledFiles
import dev.neoworks.pathways.core.map.style.MapAssetInstaller
import dev.neoworks.pathways.core.map.style.MapStyleProvider
import dev.neoworks.pathways.core.map.style.ResourceBundledFiles
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Wires the map's style: it needs `InstalledRegionRepository`, `AppDirectories` and
 * `AppDispatchers` from other modules.
 */
val mapModule: Module = module {
    single<BundledFiles> { ResourceBundledFiles }
    single { MapAssetInstaller(directories = get(), dispatchers = get(), bundle = get()) }
    single { MapStyleProvider(installedRegions = get(), assets = get(), bundle = get(), dispatchers = get()) }
}
