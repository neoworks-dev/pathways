package dev.neoworks.pathways.core.map.style

import dev.neoworks.pathways.core.common.AppDispatchers
import dev.neoworks.pathways.core.data.InstalledRegionRepository
import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.PackageFileKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

/**
 * The MapLibre style for the installed regions, rebuilt whenever a region is installed,
 * updated or deleted.
 */
internal class MapStyleProvider(
    private val installedRegions: InstalledRegionRepository,
    private val assets: MapAssetInstaller,
    private val bundle: BundledFiles,
    private val dispatchers: AppDispatchers,
) {
    /** Emits the style JSON of [theme], first for the regions installed now, then after each change. */
    fun styles(theme: MapTheme): Flow<String> = installedRegions.installed
        .map { regions -> regions.mapNotNull(::tilesOf).sortedBy { it.regionId.value } }
        .distinctUntilChanged()
        .map { tiles -> builder().build(tiles, assets.install().getOrNull(), theme) }
        .flowOn(dispatchers.default)

    private suspend fun builder(): MapStyleBuilder {
        val template = Json.parseToJsonElement(bundle.read(TEMPLATE_FILE).decodeToString()).jsonObject
        return MapStyleBuilder(template)
    }

    private fun tilesOf(region: InstalledRegion): RegionTiles? {
        if (PackageFileKind.Map !in region.kinds) return null
        return RegionTiles(region.id, "${region.directory.trimEnd('/')}/${PackageFileKind.Map.installedName}")
    }

    private companion object {
        const val TEMPLATE_FILE = "style.json"
    }
}
