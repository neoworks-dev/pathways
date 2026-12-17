package dev.neoworks.pathways.tools.regionbuilder.map

import dev.neoworks.pathways.tools.regionbuilder.BuildFailure
import dev.neoworks.pathways.tools.regionbuilder.BuilderLog
import dev.neoworks.pathways.tools.regionbuilder.ensureDirectory
import dev.neoworks.pathways.tools.regionbuilder.sha256
import java.io.File
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/**
 * The Planetiler release that renders the OpenMapTiles schema, downloaded once into the work directory.
 *
 * Planetiler's OpenMapTiles profile is not published to Maven Central (only its core library is), and
 * releases after 0.10.x need Java 25, so the builder runs the pinned release jar as a separate process.
 */
internal class PlanetilerJar(private val workDirectory: File, private val explicitJar: File? = null) {
    /** The jar to run: [explicitJar] if given, else the pinned release, downloaded and verified on first use. */
    fun ensure(): File {
        explicitJar?.let { return it }
        val jar = File(workDirectory, "tools/planetiler-$VERSION.jar")
        if (jar.isFile && jar.sha256() == SHA256) return jar

        BuilderLog.info("Downloading Planetiler $VERSION (about 90 MB) to ${jar.path}")
        jar.parentFile.ensureDirectory()
        val partial = File(jar.parentFile, jar.name + ".part")
        download(URI.create(URL), partial)
        if (partial.sha256() != SHA256) {
            partial.delete()
            throw BuildFailure("The downloaded Planetiler jar does not match the expected checksum; try again or pass --planetiler-jar.")
        }
        if (!partial.renameTo(jar)) throw BuildFailure("Cannot move ${partial.path} to ${jar.path}")
        return jar
    }

    private fun download(uri: URI, target: File) {
        val client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(30)).build()
        val request = HttpRequest.newBuilder(uri).GET().build()
        try {
            val response = client.send(request, HttpResponse.BodyHandlers.ofFile(target.toPath()))
            if (response.statusCode() != HTTP_OK) throw BuildFailure("Downloading $uri failed: HTTP ${response.statusCode()}")
        } catch (error: IOException) {
            throw BuildFailure(
                "Downloading $uri failed (${error.message}). Check the connection, or download the jar yourself and pass --planetiler-jar.",
                error,
            )
        }
    }

    companion object {
        /** The newest Planetiler that runs on Java 21, the version the app and builder are built with. */
        const val VERSION = "0.10.2"
        const val SHA256 = "f310bd0413e2e4512b27f4046d418664e8e1d3bf31603c2a70e23de06c167e4d"
        private const val URL = "https://github.com/onthegomap/planetiler/releases/download/v$VERSION/planetiler.jar"
        private const val HTTP_OK = 200
    }
}
