package dev.neoworks.pathways.core.map.style

import dev.neoworks.pathways.core.model.PackageFileKind
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MapStyleProviderTest {
    private val files = FakeBundledFiles(
        mapOf(
            "style.json" to """{"version":8,"layers":[{"id":"land","type":"fill","source":"openmaptiles"}]}""".encodeToByteArray(),
            "assets.txt" to "1\nsprite/sprite.json\n".encodeToByteArray(),
            "sprite/sprite.json" to "{}".encodeToByteArray(),
        ),
    )
    private val regions = FakeInstalledRegions()
    private val provider =
        MapStyleProvider(regions, MapAssetInstaller(FakeDirectories(), UnconfinedDispatchers, files), files, UnconfinedDispatchers)

    @Test
    fun withoutRegionsTheStyleHasNoSources() = runTest {
        val style = provider.styles(MapTheme.Light).first()

        assertTrue("\"sources\":{}" in style)
        assertFalse("land@" in style)
    }

    @Test
    fun aNewlyInstalledRegionAppearsInANewStyle() = runTest {
        val styles = mutableListOf<String>()
        val job = launch { provider.styles(MapTheme.Light).take(2).toList(styles) }
        runCurrent()

        regions.state.value = listOf(installedRegion("europe/germany/bremen"))
        job.join()

        assertTrue("pmtiles://file:///app/regions/europe/germany/bremen/map.pmtiles" in styles[1])
        assertTrue("land@europe/germany/bremen" in styles[1])
    }

    @Test
    fun regionsWithoutMapFilesAreIgnored() = runTest {
        regions.state.value = listOf(installedRegion("europe/germany/bremen", kinds = setOf(PackageFileKind.Search)))

        val style = provider.styles(MapTheme.Light).first()

        assertFalse("region:" in style)
    }

    @Test
    fun theStyleIsRebuiltOnlyWhenTheMapRegionsChange() = runTest {
        val styles = mutableListOf<String>()
        val job = launch { provider.styles(MapTheme.Light).take(3).toList(styles) }
        val bremen = installedRegion("europe/germany/bremen")
        runCurrent()

        regions.state.value = listOf(bremen)
        runCurrent()
        regions.state.value = listOf(bremen.copy(sizeBytes = 99))
        runCurrent()
        regions.state.value = listOf(bremen, installedRegion("europe/germany/hamburg"))
        job.join()

        assertEquals(3, styles.size)
        assertTrue("hamburg" in styles[2])
    }
}
