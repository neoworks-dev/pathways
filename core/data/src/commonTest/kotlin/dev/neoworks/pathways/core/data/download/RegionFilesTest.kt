package dev.neoworks.pathways.core.data.download

import dev.neoworks.pathways.core.data.testing.FakeAppDirectories
import dev.neoworks.pathways.core.model.PackageFileKind
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.test.runTest
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Fails the move of a staged file named [failOn] into place, like a disk error halfway through a commit. */
private class MoveFailingFileSystem(delegate: FakeFileSystem, private val failOn: String) : ForwardingFileSystem(delegate) {
    override fun atomicMove(source: Path, target: Path) {
        if (target.name == failOn && source.segments.contains("new")) throw IOException("disk error")
        super.atomicMove(source, target)
    }
}

class RegionFilesTest {
    private val fileSystem = FakeFileSystem()
    private val directories = FakeAppDirectories(fileSystem)
    private val files = RegionFiles(directories)
    private val germany = RegionId("europe/germany")
    private val bremen = RegionId("europe/germany/bremen")

    private fun write(path: Path, text: String) {
        path.parent?.let(fileSystem::createDirectories)
        fileSystem.write(path) { writeUtf8(text) }
    }

    private fun read(path: Path): String = fileSystem.read(path) { readUtf8() }

    @Test
    fun `removing a region keeps its child regions and prunes empty directories`() {
        write(files.regionDirectory(germany) / "map.pmtiles", "germany")
        write(files.regionDirectory(bremen) / "map.pmtiles", "bremen")

        files.remove(germany)

        assertFalse(fileSystem.exists(files.regionDirectory(germany) / "map.pmtiles"))
        assertEquals("bremen", read(files.regionDirectory(bremen) / "map.pmtiles"))

        files.remove(bremen)

        assertFalse(fileSystem.exists(directories.regions / "europe"), "empty parents are removed")
        assertTrue(fileSystem.exists(directories.regions))
    }

    @Test
    fun `a failed commit rolls the old files back`() {
        val failing = RegionFiles(FakeAppDirectories(MoveFailingFileSystem(fileSystem, failOn = "search.sqlite")))
        val directory = failing.regionDirectory(bremen)
        write(directory / "map.pmtiles", "old map")
        write(directory / "search.sqlite", "old search")
        val staging = failing.newStagingDirectory(bremen)
        write(staging / "map.pmtiles", "new map")
        write(staging / "search.sqlite", "new search")

        assertFailsWith<IOException> { failing.commit(bremen) }

        assertEquals("old map", read(directory / "map.pmtiles"))
        assertEquals("old search", read(directory / "search.sqlite"))
    }

    @Test
    fun `an interrupted commit is rolled back on the next start`() = runTest {
        val directory = files.regionDirectory(bremen)
        // State left behind by a crash after the old map was moved aside and before the new one was placed.
        write(directory / "search.sqlite", "old search")
        val staging = files.newStagingDirectory(bremen)
        write(staging.parent!! / "previous" / "map.pmtiles", "old map")
        write(staging / "map.pmtiles", "new map")

        files.ensureRecovered()

        assertEquals("old map", read(directory / "map.pmtiles"))
        assertEquals("old search", read(directory / "search.sqlite"))
        assertFalse(fileSystem.exists(directories.regions / ".staging" / "europe~germany~bremen"))
    }

    @Test
    fun `a finished commit that was not cleaned up is kept on the next start`() = runTest {
        val directory = files.regionDirectory(bremen)
        write(directory / "map.pmtiles", "new map")
        val stagingDirectory = directories.regions / ".staging" / "europe~germany~bremen"
        write(stagingDirectory / "previous" / "map.pmtiles", "old map")
        write(stagingDirectory / "committed", "")

        files.ensureRecovered()

        assertEquals("new map", read(directory / "map.pmtiles"))
        assertFalse(fileSystem.exists(stagingDirectory))
    }

    @Test
    fun `size on disk adds files and the routing directory`() {
        val directory = files.regionDirectory(bremen)
        write(directory / "map.pmtiles", "12345")
        write(directory / "routing" / "a", "123")
        write(directory / "routing" / "b" / "c", "12")

        assertEquals(10, files.sizeOnDisk(bremen, setOf(PackageFileKind.Map, PackageFileKind.Search, PackageFileKind.Routing)))
    }
}
