package dev.neoworks.pathways.tools.regionbuilder.routing

import dev.neoworks.pathways.core.routing.graphhopper.RoutingGraphBuilder
import dev.neoworks.pathways.tools.regionbuilder.BuildFailure
import dev.neoworks.pathways.tools.regionbuilder.BuilderLog
import dev.neoworks.pathways.tools.regionbuilder.deleteRecursivelyOrFail
import dev.neoworks.pathways.tools.regionbuilder.ensureDirectory
import java.io.File
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Builds `routing.zip`: a GraphHopper graph for the profiles car, bike and foot. */
internal object RoutingStep {
    /**
     * Imports [osmFile] into a graph in [graphDirectory] (a scratch directory, emptied first) and zips
     * its files, without a top-level folder, into [output]. The app unzips it into the region's `routing/`.
     */
    fun build(osmFile: File, graphDirectory: File, output: File) {
        graphDirectory.deleteRecursivelyOrFail()
        output.parentFile.ensureDirectory()
        try {
            RoutingGraphBuilder.build(osmFile, graphDirectory)
        } catch (error: OutOfMemoryError) {
            throw BuildFailure("Out of memory while building the routing graph; run with a larger heap, e.g. JAVA_OPTS=-Xmx12g", error)
        } catch (@Suppress("TooGenericExceptionCaught") error: RuntimeException) {
            throw BuildFailure("Building the routing graph failed: ${error.message}", error)
        }
        BuilderLog.info("Zipping the graph")
        zip(graphDirectory, output)
    }

    private fun zip(directory: File, output: File) {
        val files = directory.listFiles { file -> file.isFile }?.sortedBy { it.name }.orEmpty()
        if (files.none { it.name == "properties" }) throw BuildFailure("GraphHopper wrote no graph to ${directory.path}")
        output.deleteRecursivelyOrFail()
        ZipOutputStream(output.outputStream().buffered()).use { zip ->
            zip.setLevel(Deflater.DEFAULT_COMPRESSION)
            for (file in files) {
                zip.putNextEntry(ZipEntry(file.name))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }
}
