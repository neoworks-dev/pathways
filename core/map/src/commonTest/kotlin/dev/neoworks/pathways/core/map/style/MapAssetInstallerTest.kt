package dev.neoworks.pathways.core.map.style

import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MapAssetInstallerTest {
    private val fileSystem = FakeFileSystem()
    private val directories = FakeDirectories(fileSystem)

    private fun bundle(version: String = "1") = FakeBundledFiles(
        mapOf(
            "assets.txt" to "$version\nglyphs/a/0-255.pbf\nsprite/sprite.json\n".encodeToByteArray(),
            "glyphs/a/0-255.pbf" to byteArrayOf(1, 2, 3),
            "sprite/sprite.json" to "{}".encodeToByteArray(),
        ),
    )

    private fun installer(bundle: FakeBundledFiles) = MapAssetInstaller(directories, UnconfinedDispatchers, bundle)

    @Test
    fun manifestHasAVersionAndPaths() {
        val manifest = AssetManifest.parse("2\n\na/b.pbf \nc.json\n")

        assertEquals(AssetManifest("2", listOf("a/b.pbf", "c.json")), manifest)
    }

    @Test
    fun copiesTheListedFilesAndReturnsMapLibreUrls() = runTest {
        val resources = installer(bundle()).install().getOrThrow()

        val root = "/app/map-assets/v1".toPath()
        assertTrue(fileSystem.read(root / "glyphs/a/0-255.pbf") { readByteArray() }.contentEquals(byteArrayOf(1, 2, 3)))
        assertEquals("file:///app/map-assets/v1/sprite/sprite", resources.spriteUrl)
        assertEquals("file:///app/map-assets/v1/glyphs/{fontstack}/{range}.pbf", resources.glyphsUrl)
    }

    @Test
    fun copiesOnlyOncePerProcess() = runTest {
        val bundle = bundle()
        val installer = installer(bundle)

        installer.install().getOrThrow()
        installer.install().getOrThrow()

        assertEquals(1, bundle.reads.count { it == "assets.txt" })
    }

    @Test
    fun skipsTheCopyWhenAnEarlierRunFinishedIt() = runTest {
        installer(bundle()).install().getOrThrow()
        val second = bundle()

        installer(second).install().getOrThrow()

        assertEquals(listOf("assets.txt"), second.reads)
    }

    @Test
    fun redoesAnInterruptedCopy() = runTest {
        installer(bundle()).install().getOrThrow()
        fileSystem.delete("/app/map-assets/v1/.complete".toPath())
        fileSystem.delete("/app/map-assets/v1/glyphs/a/0-255.pbf".toPath())

        installer(bundle()).install().getOrThrow()

        assertTrue(fileSystem.exists("/app/map-assets/v1/glyphs/a/0-255.pbf".toPath()))
    }

    @Test
    fun removesOlderVersions() = runTest {
        installer(bundle("1")).install().getOrThrow()

        installer(bundle("2")).install().getOrThrow()

        assertFalse(fileSystem.exists("/app/map-assets/v1".toPath()))
        assertTrue(fileSystem.exists("/app/map-assets/v2".toPath()))
    }

    @Test
    fun aMissingBundledFileIsAFailureNotACrash() = runTest {
        val result = installer(FakeBundledFiles(emptyMap())).install()

        assertTrue(result.isFailure)
    }
}
