package dev.neoworks.pathways.tools.regionbuilder.catalog

import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.RegionId
import dev.neoworks.pathways.tools.regionbuilder.BuildFailure
import dev.neoworks.pathways.tools.regionbuilder.pack.BuilderJson
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import java.io.File

/**
 * One entry of `regions.json`: a display name (and, for grouping nodes, optionally an extent) for a
 * region id. The file is a JSON array of these, e.g.
 * `[{"id": "europe", "name": "Europe"}, {"id": "europe/germany", "name": "Germany"}]`.
 */
@Serializable
internal data class RegionNameEntry(val id: RegionId, val name: String, val bbox: BoundingBox? = null)

/** Display names for catalog nodes, from the optional `regions.json`. */
internal class RegionNames(entries: List<RegionNameEntry> = emptyList()) {
    private val byId = entries.associateBy { it.id }

    /** The name configured for [id], else a readable version of its last path segment (`north-america` becomes `North America`). */
    fun nameOf(id: RegionId): String = byId[id]?.name ?: defaultName(id)

    fun hasName(id: RegionId): Boolean = id in byId

    /** The extent configured for a grouping node, if any; otherwise it is the union of its children. */
    fun boundsOf(id: RegionId): BoundingBox? = byId[id]?.bbox

    companion object {
        fun defaultName(id: RegionId): String =
            id.value.substringAfterLast('/').split('-').joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }

        fun load(file: File): RegionNames {
            if (!file.isFile) throw BuildFailure("${file.path} does not exist")
            val entries = try {
                BuilderJson.decodeFromString(ListSerializer(RegionNameEntry.serializer()), file.readText())
            } catch (error: SerializationException) {
                throw BuildFailure("${file.path} is not a valid regions file: ${error.message}", error)
            } catch (error: IllegalArgumentException) {
                throw BuildFailure("${file.path} is not a valid regions file: ${error.message}", error)
            }
            return RegionNames(entries)
        }
    }
}
