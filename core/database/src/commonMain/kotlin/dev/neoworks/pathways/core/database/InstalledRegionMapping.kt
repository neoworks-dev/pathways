package dev.neoworks.pathways.core.database

import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.InstalledRegion
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

private const val KIND_SEPARATOR = ","

internal fun InstalledRegion.toEntity(installedAt: Instant): InstalledRegionEntity = InstalledRegionEntity(
    id = id.value,
    name = name,
    west = bounds.west,
    south = bounds.south,
    east = bounds.east,
    north = bounds.north,
    version = version.toString(),
    sizeBytes = sizeBytes,
    directory = directory,
    kinds = kinds.joinToString(KIND_SEPARATOR) { it.name },
    installedAtEpochMillis = installedAt.toEpochMilliseconds(),
)

internal fun InstalledRegionEntity.toModel(): InstalledRegion = InstalledRegion(
    id = RegionId(id),
    name = name,
    bounds = BoundingBox(west = west, south = south, east = east, north = north),
    version = LocalDate.parse(version),
    sizeBytes = sizeBytes,
    directory = directory,
    kinds = kinds.split(KIND_SEPARATOR).mapNotNull { name -> PackageFileKind.entries.firstOrNull { it.name == name } }.toSet(),
)
