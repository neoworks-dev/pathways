package dev.neoworks.pathways.feature.regions

import dev.neoworks.pathways.core.data.CatalogException
import dev.neoworks.pathways.core.model.DownloadFailure
import dev.neoworks.pathways.core.model.DownloadState
import dev.neoworks.pathways.core.model.RegionId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class RegionsViewModelTest {
    private val catalogRepository = FakeCatalogRepository()
    private val installedRepository = FakeInstalledRepository()
    private val downloader = FakeDownloader()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(): RegionsViewModel {
        val viewModel = RegionsViewModel(catalogRepository, installedRepository, downloader)
        // The state only runs while somebody collects it, as with the real screen.
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private fun RegionsViewModel.rows() = uiState.value.browseRows.map { it.name }

    @Test
    fun `shows the top level of the catalog once it is loaded`() = runTest {
        catalogRepository.refreshResult = Result.success(sampleCatalog)

        val state = viewModel().uiState.value

        assertEquals(CatalogStatus.Ready, state.catalog)
        assertEquals(listOf("Africa", "Europe"), state.browseRows.map { it.name })
        assertEquals(listOf(1, 2), state.browseRows.map { it.childCount })
        assertEquals(RegionStatus.NotDownloadable, state.browseRows.first().status)
        assertEquals(false, state.isRefreshing)
    }

    @Test
    fun `drills down and back up through continent country and region`() = runTest {
        catalogRepository.refreshResult = Result.success(sampleCatalog)
        val viewModel = viewModel()

        viewModel.openFolder(RegionId("europe"))
        assertEquals(listOf("Andorra", "Germany"), viewModel.rows())
        assertEquals(listOf("Europe"), viewModel.uiState.value.breadcrumb.map { it.name })

        viewModel.openFolder(RegionId("europe/germany"))
        assertEquals(listOf("Bremen", "Hamburg"), viewModel.rows())
        assertEquals(listOf("Europe", "Germany"), viewModel.uiState.value.breadcrumb.map { it.name })
        assertEquals(true, viewModel.uiState.value.canNavigateUp)

        viewModel.navigateUp()
        assertEquals(listOf("Andorra", "Germany"), viewModel.rows())

        viewModel.openFolder(null)
        assertEquals(listOf("Africa", "Europe"), viewModel.rows())
        assertEquals(false, viewModel.uiState.value.canNavigateUp)
    }

    @Test
    fun `the filter searches the whole catalog and shows where a match lives`() = runTest {
        catalogRepository.refreshResult = Result.success(sampleCatalog)
        val viewModel = viewModel()

        viewModel.changeQuery("ham")

        val rows = viewModel.uiState.value.browseRows
        assertEquals(listOf("Hamburg"), rows.map { it.name })
        assertEquals("Europe › Germany", rows.single().path)
        assertEquals(true, viewModel.uiState.value.canNavigateUp)

        viewModel.navigateUp()
        assertEquals("", viewModel.uiState.value.query)
        assertEquals(listOf("Africa", "Europe"), viewModel.rows())
    }

    @Test
    fun `opening a folder from the results leaves the search`() = runTest {
        catalogRepository.refreshResult = Result.success(sampleCatalog)
        val viewModel = viewModel()
        viewModel.changeQuery("germ")

        viewModel.openFolder(RegionId("europe/germany"))

        assertEquals("", viewModel.uiState.value.query)
        assertEquals(listOf("Bremen", "Hamburg"), viewModel.rows())
    }

    @Test
    fun `offline without a saved catalog says so and can retry`() = runTest {
        catalogRepository.refreshResult = Result.failure(CatalogException.Network(RuntimeException("no route")))
        val viewModel = viewModel()

        assertEquals(CatalogStatus.Unavailable(CatalogProblem.Offline), viewModel.uiState.value.catalog)

        catalogRepository.refreshResult = Result.success(sampleCatalog)
        viewModel.refresh()

        assertEquals(CatalogStatus.Ready, viewModel.uiState.value.catalog)
        assertEquals(2, catalogRepository.refreshCalls)
    }

    @Test
    fun `offline with a saved catalog keeps browsing and notes the list may be old`() = runTest {
        catalogRepository.current.value = sampleCatalog
        catalogRepository.refreshResult = Result.failure(CatalogException.Network(RuntimeException("no route")))

        val state = viewModel().uiState.value

        assertEquals(CatalogStatus.Ready, state.catalog)
        assertEquals(CatalogProblem.Offline, state.staleCatalogProblem)
        assertEquals(2, state.browseRows.size)
    }

    @Test
    fun `a catalog for a newer app is reported as such`() = runTest {
        catalogRepository.refreshResult = Result.failure(CatalogException.UnsupportedSchema(2))

        assertEquals(CatalogStatus.Unavailable(CatalogProblem.AppTooOld), viewModel().uiState.value.catalog)
    }

    @Test
    fun `rows show installed update and progress states`() = runTest {
        catalogRepository.refreshResult = Result.success(sampleCatalog)
        installedRepository.current.value = listOf(
            installedRegion("europe/andorra", "Andorra"),
            installedRegion("europe/germany/bremen", "Bremen", version = LocalDate(2026, 11, 1)),
        )
        downloader.states.value = mapOf(
            RegionId("europe/germany/hamburg") to DownloadState.Downloading(25, 100),
            RegionId("europe/germany") to DownloadState.Failed(DownloadFailure.NotEnoughStorage),
        )
        val viewModel = viewModel()

        viewModel.openFolder(RegionId("europe"))
        assertEquals(RegionStatus.Installed, viewModel.uiState.value.browseRows.first { it.name == "Andorra" }.status)
        assertEquals(
            RegionStatus.Failed(DownloadFailure.NotEnoughStorage),
            viewModel.uiState.value.browseRows.first {
                it.name == "Germany"
            }.status,
        )

        viewModel.openFolder(RegionId("europe/germany"))
        val statuses = viewModel.uiState.value.browseRows.associate { it.name to it.status }
        assertEquals(RegionStatus.UpdateAvailable(LocalDate(2026, 11, 1), LocalDate(2026, 12, 1)), statuses["Bremen"])
        assertEquals(RegionStatus.Downloading(25, 100), statuses["Hamburg"])
        assertEquals(0.25f, (statuses["Hamburg"] as RegionStatus.Downloading).fraction)
    }

    @Test
    fun `rows show the package size and not the size of the children`() = runTest {
        catalogRepository.refreshResult = Result.success(sampleCatalog)
        val viewModel = viewModel()

        viewModel.openFolder(RegionId("europe"))

        val germany = viewModel.uiState.value.browseRows.first { it.name == "Germany" }
        assertEquals(4_000_000_000, germany.sizeBytes)
        assertEquals(2, germany.childCount)
    }

    @Test
    fun `download starts the catalog's newest version of the region`() = runTest {
        catalogRepository.refreshResult = Result.success(sampleCatalog)
        val viewModel = viewModel()

        viewModel.download(RegionId("europe/andorra"))
        viewModel.cancelDownload(RegionId("europe/germany"))

        assertEquals(listOf(RegionId("europe/andorra")), downloader.started.map { it.id })
        assertEquals(listOf(RegionId("europe/germany")), downloader.cancelled)
    }

    @Test
    fun `downloaded tab lists installed regions with total size and running downloads`() = runTest {
        catalogRepository.refreshResult = Result.success(sampleCatalog)
        installedRepository.current.value = listOf(
            installedRegion("europe/germany/hamburg", "Hamburg", sizeBytes = 80_000_000),
            installedRegion("europe/andorra", "Andorra", sizeBytes = 5_000_000, version = LocalDate(2026, 10, 1)),
        )
        downloader.states.value = mapOf(RegionId("africa/morocco") to DownloadState.Queued)
        val viewModel = viewModel()

        viewModel.selectTab(RegionsTab.Downloaded)

        val downloaded = viewModel.uiState.value.downloaded
        assertEquals(RegionsTab.Downloaded, viewModel.uiState.value.tab)
        assertEquals(85_000_000, downloaded.totalBytes)
        assertEquals(listOf("Andorra", "Hamburg"), downloaded.installed.map { it.name })
        assertIs<RegionStatus.UpdateAvailable>(downloaded.installed.first().status)
        assertEquals(RegionStatus.Installed, downloaded.installed.last().status)
        assertEquals(listOf("Morocco"), downloaded.inProgress.map { it.name })
        assertEquals(RegionStatus.Queued, downloaded.inProgress.single().status)
    }

    @Test
    fun `deleting asks first and removes the region once confirmed`() = runTest {
        catalogRepository.refreshResult = Result.success(sampleCatalog)
        installedRepository.current.value = listOf(installedRegion("europe/andorra", "Andorra", sizeBytes = 5_000_000))
        val viewModel = viewModel()

        viewModel.requestDeletion(RegionId("europe/andorra"))
        assertEquals(DeletionRequest(RegionId("europe/andorra"), "Andorra", 5_000_000), viewModel.uiState.value.pendingDeletion)

        viewModel.dismissDeletion()
        assertNull(viewModel.uiState.value.pendingDeletion)
        assertEquals(emptyList(), installedRepository.deleted)

        viewModel.requestDeletion(RegionId("europe/andorra"))
        viewModel.confirmDeletion()

        assertNull(viewModel.uiState.value.pendingDeletion)
        assertEquals(listOf(RegionId("europe/andorra")), installedRepository.deleted)
        assertEquals(emptyList(), viewModel.uiState.value.downloaded.installed)
    }
}
