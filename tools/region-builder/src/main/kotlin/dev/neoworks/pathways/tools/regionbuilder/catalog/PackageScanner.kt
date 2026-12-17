package dev.neoworks.pathways.tools.regionbuilder.catalog

import dev.neoworks.pathways.core.model.CatalogRegion
import dev.neoworks.pathways.tools.regionbuilder.BuildFailure
import dev.neoworks.pathways.tools.regionbuilder.BuilderLog
import dev.neoworks.pathways.tools.regionbuilder.pack.BuilderJson
import dev.neoworks.pathways.tools.regionbuilder.pack.PackageLayout
import kotlinx.serialization.SerializationException
import java.io.File

/** Finds the packages built under an output root. */
internal object PackageScanner {
    /**
     * Reads every `region.json` below [root] and keeps the newest version of each region. Checks that the
     * files the descriptor lists exist with the recorded size, so a half-copied folder fails here and not on a phone.
     */
    fun scan(root: File): List<CatalogRegion> {
        if (!root.isDirectory) throw BuildFailure("${root.path} is not a directory")
        val descriptors = root.walkTopDown().filter { it.isFile && it.name == PackageLayout.DESCRIPTOR_NAME }.toList()
        if (descriptors.isEmpty()) {
            throw BuildFailure(
                "No built packages (${PackageLayout.DESCRIPTOR_NAME}) found below ${root.path}; run `build` first.",
            )
        }

        val newest = descriptors.map { readDescriptor(it, root) }.groupBy { it.id }.map { (_, versions) -> versions.maxBy { version(it) } }
        newest.forEach { BuilderLog.info("  ${it.id} ${version(it)}: ${it.name}") }
        return newest
    }

    private fun version(region: CatalogRegion) = checkNotNull(region.regionPackage).version

    private fun readDescriptor(descriptor: File, root: File): CatalogRegion {
        val region = try {
            BuilderJson.decodeFromString(CatalogRegion.serializer(), descriptor.readText())
        } catch (error: SerializationException) {
            throw BuildFailure("${descriptor.path} is not a valid package descriptor: ${error.message}", error)
        } catch (error: IllegalArgumentException) {
            throw BuildFailure("${descriptor.path} is not a valid package descriptor: ${error.message}", error)
        }
        val regionPackage = region.regionPackage ?: throw BuildFailure("${descriptor.path} has no package")
        for (entry in regionPackage.files) {
            val file = File(root, entry.url)
            if (!file.isFile) throw BuildFailure("${descriptor.path} lists ${entry.url}, which does not exist below ${root.path}")
            if (file.length() != entry.sizeBytes) {
                throw BuildFailure(
                    "${entry.url} is ${file.length()} bytes but ${descriptor.path} says ${entry.sizeBytes}; rebuild the package.",
                )
            }
        }
        return region
    }
}
