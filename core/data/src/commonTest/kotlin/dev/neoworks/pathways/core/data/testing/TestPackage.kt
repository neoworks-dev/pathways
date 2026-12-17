package dev.neoworks.pathways.core.data.testing

import dev.neoworks.pathways.core.model.BoundingBox
import dev.neoworks.pathways.core.model.CatalogRegion
import dev.neoworks.pathways.core.model.PackageFile
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RegionId
import dev.neoworks.pathways.core.model.RegionPackage
import kotlinx.datetime.LocalDate
import okio.Buffer
import okio.ByteString
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString

const val FILE_BASE_URL = "https://maps.example.org/pathways/"

/** The bytes of a region package's files, and a [CatalogRegion] that describes them with correct sizes and hashes. */
class TestPackage(
    val id: RegionId,
    val version: LocalDate,
    val mapBytes: ByteString = "map-$id-$version".repeat(1000).encodeUtf8(),
    val searchBytes: ByteString = "search-$id-$version".repeat(100).encodeUtf8(),
    val routingEntries: Map<String, String> = mapOf("nodes" to "n".repeat(500), "sub/edges" to "e".repeat(500)),
) {
    val routingZip: ByteString = zipOf(routingEntries)

    /** Served files by absolute URL. */
    val served: Map<String, ByteString> = mapOf(
        url(PackageFileKind.Map) to mapBytes,
        url(PackageFileKind.Search) to searchBytes,
        url(PackageFileKind.Routing) to routingZip,
    )

    fun region(name: String = "Region ${id.value}", corruptHash: PackageFileKind? = null): CatalogRegion = CatalogRegion(
        id = id,
        name = name,
        bounds = BoundingBox(0.0, 0.0, 1.0, 1.0),
        regionPackage = RegionPackage(
            version = version,
            files = listOf(
                file(PackageFileKind.Map, mapBytes, corruptHash),
                file(PackageFileKind.Search, searchBytes, corruptHash),
                file(PackageFileKind.Routing, routingZip, corruptHash),
            ),
        ),
    )

    fun url(kind: PackageFileKind): String = "$FILE_BASE_URL${id.value}/$version/${kind.fileNameOnServer}"

    private fun file(kind: PackageFileKind, bytes: ByteString, corruptHash: PackageFileKind?) = PackageFile(
        kind = kind,
        url = url(kind),
        sizeBytes = bytes.size.toLong(),
        sha256 = if (kind == corruptHash) "0".repeat(64) else bytes.sha256().hex(),
    )

    private val PackageFileKind.fileNameOnServer: String
        get() = if (this == PackageFileKind.Routing) "routing.zip" else installedName
}

/** A zip archive with uncompressed ("stored") entries, enough for okio to read. */
fun zipOf(entries: Map<String, String>): ByteString {
    val archive = Buffer()
    val central = Buffer()
    for ((name, content) in entries) {
        val data = content.encodeUtf8()
        val crc = crc32(data.toByteArray())
        val offset = archive.size
        archive.writeIntLe(LOCAL_HEADER).writeShortLe(VERSION).writeShortLe(0).writeShortLe(0)
            .writeShortLe(0).writeShortLe(DOS_DATE)
            .writeIntLe(crc).writeIntLe(data.size).writeIntLe(data.size)
            .writeShortLe(name.length).writeShortLe(0).writeUtf8(name).write(data)
        central.writeIntLe(CENTRAL_HEADER).writeShortLe(VERSION).writeShortLe(VERSION).writeShortLe(0).writeShortLe(0)
            .writeShortLe(0).writeShortLe(DOS_DATE)
            .writeIntLe(crc).writeIntLe(data.size).writeIntLe(data.size)
            .writeShortLe(name.length).writeShortLe(0).writeShortLe(0).writeShortLe(0).writeShortLe(0)
            .writeIntLe(0).writeIntLe(offset.toInt()).writeUtf8(name)
    }
    val centralOffset = archive.size
    val centralSize = central.size
    archive.writeAll(central)
    archive.writeIntLe(END_HEADER).writeShortLe(0).writeShortLe(0)
        .writeShortLe(entries.size).writeShortLe(entries.size)
        .writeIntLe(centralSize.toInt()).writeIntLe(centralOffset.toInt()).writeShortLe(0)
    return archive.readByteArray().toByteString()
}

private const val LOCAL_HEADER = 0x04034b50
private const val CENTRAL_HEADER = 0x02014b50
private const val END_HEADER = 0x06054b50
private const val VERSION = 20
private const val DOS_DATE = (1 shl 5) or 1 // 1980-01-01

private fun crc32(bytes: ByteArray): Int {
    var crc = -1
    for (byte in bytes) {
        crc = crc xor (byte.toInt() and 0xFF)
        repeat(8) { crc = if (crc and 1 != 0) (crc ushr 1) xor 0xEDB88320.toInt() else crc ushr 1 }
    }
    return crc.inv()
}
