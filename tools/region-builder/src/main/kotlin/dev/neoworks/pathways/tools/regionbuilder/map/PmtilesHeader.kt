package dev.neoworks.pathways.tools.regionbuilder.map

import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.tools.regionbuilder.BuildFailure
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** The facts of a PMTiles v3 archive's 127-byte header that the builder checks or reuses. */
internal data class PmtilesHeader(val version: Int, val minZoom: Int, val maxZoom: Int, val bounds: BoundingBox) {
    companion object {
        private const val HEADER_SIZE = 127
        private const val MAGIC = "PMTiles"
        private const val VERSION_OFFSET = 7
        private const val MIN_ZOOM_OFFSET = 100
        private const val MAX_ZOOM_OFFSET = 101
        private const val BOUNDS_OFFSET = 102
        private const val DEGREE_SCALE = 1e7

        /** Reads the header of [file]; throws [BuildFailure] if it is not a PMTiles archive. */
        fun read(file: File): PmtilesHeader {
            val bytes = ByteArray(HEADER_SIZE)
            try {
                file.inputStream().use {
                    if (it.readNBytes(bytes, 0, HEADER_SIZE) <
                        HEADER_SIZE
                    ) {
                        throw BuildFailure("${file.path} is too short for PMTiles")
                    }
                }
            } catch (error: IOException) {
                throw BuildFailure("Cannot read ${file.path}: ${error.message}", error)
            }
            if (String(bytes, 0, MAGIC.length, Charsets.US_ASCII) != MAGIC) throw BuildFailure("${file.path} is not a PMTiles archive")
            val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            fun degrees(offset: Int) = buffer.getInt(offset) / DEGREE_SCALE
            return PmtilesHeader(
                version = bytes[VERSION_OFFSET].toInt(),
                minZoom = bytes[MIN_ZOOM_OFFSET].toInt(),
                maxZoom = bytes[MAX_ZOOM_OFFSET].toInt(),
                // The header stores min lon, min lat, max lon, max lat.
                bounds = BoundingBox(
                    degrees(BOUNDS_OFFSET),
                    degrees(BOUNDS_OFFSET + 4),
                    degrees(BOUNDS_OFFSET + 8),
                    degrees(BOUNDS_OFFSET + 12),
                ),
            )
        }
    }
}
