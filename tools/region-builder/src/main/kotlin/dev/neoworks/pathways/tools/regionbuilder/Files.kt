package dev.neoworks.pathways.tools.regionbuilder

import java.io.File
import java.io.IOException
import java.security.MessageDigest

/** Lowercase hex SHA-256 of the file's contents, as stored in the catalog. */
internal fun File.sha256(): String {
    val digest = MessageDigest.getInstance("SHA-256")
    inputStream().buffered().use { input ->
        val buffer = ByteArray(BUFFER_SIZE)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            digest.update(buffer, 0, read)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

/** Creates the directory and its parents, or fails with a readable message. */
internal fun File.ensureDirectory(): File {
    if (!isDirectory && !mkdirs()) throw BuildFailure("Cannot create directory $path")
    return this
}

/** Deletes the file or directory tree if it exists. */
internal fun File.deleteRecursivelyOrFail() {
    if (exists() && !deleteRecursively()) throw IOException("Cannot delete $path")
}

private const val BUFFER_SIZE = 64 * 1024
