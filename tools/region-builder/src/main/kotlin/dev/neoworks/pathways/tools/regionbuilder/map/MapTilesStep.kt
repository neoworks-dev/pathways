package dev.neoworks.pathways.tools.regionbuilder.map

import dev.neoworks.pathways.tools.regionbuilder.BuildFailure
import dev.neoworks.pathways.tools.regionbuilder.BuilderLog
import dev.neoworks.pathways.tools.regionbuilder.ensureDirectory
import java.io.File
import java.io.IOException

/** How Planetiler is run; see [MapTilesStep]. */
internal data class MapTilesOptions(
    val workDirectory: File,
    /** JVM heap for Planetiler, e.g. `4g`. Rule of thumb: the extract's size, at least 2g. */
    val heap: String = "4g",
    /** Download missing source data (water polygons, Natural Earth, lake centerlines) on first use. */
    val download: Boolean = true,
    val planetilerJar: File? = null,
)

/**
 * Renders the extract into a PMTiles archive (zoom 0-14, OpenMapTiles schema) with Planetiler.
 *
 * The OpenMapTiles profile also needs three global datasets: ocean/lake polygons (about 900 MB), Natural
 * Earth (about 400 MB) and lake centerlines (about 80 MB). With [MapTilesOptions.download] they are fetched
 * once into `<work>/sources` and reused by every build.
 */
internal class MapTilesStep(private val options: MapTilesOptions) {
    fun build(pbf: File, output: File) {
        val jar = PlanetilerJar(options.workDirectory, options.planetilerJar).ensure()
        val sources = File(options.workDirectory, "sources").ensureDirectory()
        val temporary = File(options.workDirectory, "tmp").ensureDirectory()
        output.parentFile.ensureDirectory()

        val command = buildList {
            add(javaExecutable())
            add("-Xmx${options.heap}")
            addAll(listOf("-jar", jar.path))
            add("--osm-path=${pbf.absolutePath}")
            add("--output=${output.absolutePath}")
            add("--download_dir=${sources.absolutePath}")
            add("--tmpdir=${temporary.absolutePath}")
            addAll(listOf("--minzoom=0", "--maxzoom=14", "--force", "--http_timeout=5m", "--http_retries=5"))
            if (options.download) add("--download")
        }
        BuilderLog.info("Running Planetiler ${PlanetilerJar.VERSION} (heap ${options.heap}, download=${options.download})")
        val exitCode = run(command)
        if (exitCode != 0) throw BuildFailure(failureMessage(exitCode))
        if (!output.isFile) throw BuildFailure("Planetiler finished but wrote no ${output.name}")
    }

    private fun run(command: List<String>): Int {
        try {
            val process = ProcessBuilder(command).redirectErrorStream(true).start()
            process.inputStream.bufferedReader().useLines { lines ->
                lines.filterNot(::isNoise).forEach { println("  planetiler: $it") }
            }
            return process.waitFor()
        } catch (error: IOException) {
            throw BuildFailure("Cannot start Planetiler: ${error.message}", error)
        }
    }

    private fun failureMessage(exitCode: Int): String {
        val hint = if (options.download) "" else " If source data is missing, run without --no-download."
        return "Planetiler failed (exit code $exitCode); see its output above.$hint " +
            "Out-of-memory errors need a larger --planetiler-heap."
    }

    /** Planetiler logs every option at start; that is a screenful of nothing useful. */
    private fun isNoise(line: String): Boolean = "DEB - argument:" in line || line.isBlank()

    private fun javaExecutable(): String = File(System.getProperty("java.home"), "bin/java").path
}
