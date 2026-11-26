package io.github.heliokii.campustrackr

import io.github.heliokii.campustrackr.data.Backend
import io.github.heliokii.campustrackr.data.Building
import io.github.heliokii.campustrackr.data.Category
import io.github.heliokii.campustrackr.data.ConnectivityMonitor
import io.github.heliokii.campustrackr.data.OfflineStore
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.data.QueuedReport
import io.github.heliokii.campustrackr.data.ReportDraft
import io.github.heliokii.campustrackr.data.ReportRepository
import io.github.heliokii.campustrackr.data.SavedCatalog
import io.github.heliokii.campustrackr.data.SendReportResult
import io.github.heliokii.campustrackr.navigation.AppRoute
import io.github.heliokii.campustrackr.ui.screens.ReportWizardViewModel
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.IOException
import java.time.Instant

private class MemoryOfflineStore : OfflineStore {
    private var catalog: SavedCatalog? = null
    private val queue = mutableListOf<QueuedReport>()

    override suspend fun loadCatalog(): SavedCatalog? = catalog
    override suspend fun saveCatalog(rowsJson: String, at: Instant) {
        catalog = SavedCatalog(at, rowsJson)
    }

    override suspend fun queued(userId: String): List<QueuedReport> = queue.filter { it.userId == userId }
    override suspend fun add(report: QueuedReport) {
        queue.add(report)
    }

    override suspend fun remove(id: String) {
        queue.removeAll { it.id == id }
    }
}

@RunWith(RobolectricTestRunner::class)
class ReportTest {
    @Before
    fun setupPlaces() {
        Backend.setDemoForTesting(true)
        Places.setForTesting(
            buildings = listOf(
                Building("cics", "CICS Building", "CICS", 4, named = true),
                Building("kiosk", "Guard House", "", 1, named = true),
            ),
            categories = listOf(
                Category("accessories", "Umbrellas and accessories"),
            ),
        )
    }

    @After
    fun tearDown() {
        Backend.setDemoForTesting(null)
        Places.setForTesting(emptyList(), emptyList())
    }

    @Test
    fun validateStepChecksEachStageAndOneFloorBuildings() {
        val now = Instant.parse("2026-11-25T08:00:00Z")
        val empty = ReportDraft(happenedAt = now)
        assertTrue(empty.pristine)
        assertEquals(mapOf("type" to "Pick lost or found."), ReportRepository.validateStep(empty, 1, now))

        val badWhat = empty.copy(lost = true, name = "a")
        val whatErrs = ReportRepository.validateStep(badWhat, 2, now)
        assertTrue("name" in whatErrs && "category" in whatErrs)

        val oneFloor = empty.copy(
            lost = false,
            name = "Black umbrella",
            categoryId = "accessories",
            buildingId = "kiosk",
            floor = null,
            happenedAt = now.minusSeconds(60),
        )
        assertEquals(1, oneFloor.floorToSave)
        assertTrue(ReportRepository.validateStep(oneFloor, 4, now).isEmpty())

        val futureDraft = oneFloor.copy(happenedAt = now.plusSeconds(120))
        assertTrue("when" in ReportRepository.validateStep(futureDraft, 3, now))
    }

    private val foundUmbrella = AppRoute.Report(type = "found", name = "Black umbrella")

    @Test
    fun shortcutAlwaysOpensStepTwoWithTheNameEvenAfterBackingOut() {
        val vm = ReportWizardViewModel()

        assertTrue(vm.start(foundUmbrella))
        assertEquals(2, vm.step)
        assertEquals(false, vm.draft.lost)
        assertEquals("Black umbrella", vm.draft.name)

        vm.step = 1
        assertTrue(vm.start(foundUmbrella))
        assertEquals(2, vm.step)
        assertEquals("Black umbrella", vm.draft.name)
    }

    @Test
    fun aTouchedDraftThatDiffersIsOnlyOverwrittenWithTheReplaceChoice() {
        val vm = ReportWizardViewModel()
        vm.draft = vm.draft.copy(lost = true, name = "Silver bottle", description = "Dented lid")
        vm.step = 3

        assertFalse(vm.start(foundUmbrella))
        assertEquals(3, vm.step)
        assertEquals("Silver bottle", vm.draft.name)
        assertEquals("Dented lid", vm.draft.description)

        assertTrue(vm.start(foundUmbrella, replace = true))
        assertEquals(2, vm.step)
        assertEquals(false, vm.draft.lost)
        assertEquals("Black umbrella", vm.draft.name)
        assertEquals("", vm.draft.description)
    }

    @Test
    fun theSameShortcutKeepsWhatWasTypedSinceAndStillOpensStepTwo() {
        val vm = ReportWizardViewModel()
        vm.start(foundUmbrella)
        vm.draft = vm.draft.copy(categoryId = "accessories", description = "Wooden handle")
        vm.step = 1

        assertTrue(vm.start(foundUmbrella))
        assertEquals(2, vm.step)
        assertEquals("Wooden handle", vm.draft.description)
    }

    @Test
    fun aPlaceOnlyShortcutFillsAnEmptyFormAndAsksBeforeChangingATouchedOne() {
        val vm = ReportWizardViewModel()
        val cicsSecondFloor = AppRoute.Report(building = "cics", floor = "2")

        assertTrue(vm.start(cicsSecondFloor))
        assertEquals(1, vm.step)
        assertEquals("cics", vm.draft.buildingId)
        assertEquals(2, vm.draft.floor)

        assertFalse(vm.start(AppRoute.Report(building = "kiosk")))
        assertEquals("cics", vm.draft.buildingId)
        // The plain Report button carries nothing, so there is nothing to ask about.
        assertTrue(vm.start(AppRoute.Report()))
        assertEquals("cics", vm.draft.buildingId)
    }

    @Test
    fun leavingAShortcutUntouchedDropsItButTypedWordsStay() {
        val vm = ReportWizardViewModel()
        vm.start(foundUmbrella)
        vm.abandon()
        assertEquals(1, vm.step)
        assertTrue(vm.draft.pristine)

        vm.start(foundUmbrella)
        vm.draft = vm.draft.copy(description = "Sample detail")
        vm.abandon()
        assertEquals(2, vm.step)
        assertEquals("Sample detail", vm.draft.description)
    }

    @Test
    fun resetReturnsTheFormToStepOne() {
        val vm = ReportWizardViewModel()
        vm.start(foundUmbrella)

        vm.reset()
        assertEquals(1, vm.step)
        assertTrue(vm.draft.pristine)

        assertTrue(vm.start(foundUmbrella))
        assertEquals(2, vm.step)
    }

    @Test
    fun aShortcutTappedWhileSendingOpensOnceTheSendIsThrough() {
        val vm = ReportWizardViewModel()
        vm.draft = vm.draft.copy(lost = true, name = "Silver bottle")
        vm.step = 4
        vm.busy = true

        assertTrue(vm.start(foundUmbrella))
        assertEquals(4, vm.step)
        assertEquals("Silver bottle", vm.draft.name)

        assertTrue(vm.sent())
        assertFalse(vm.busy)
        assertEquals(2, vm.step)
        assertEquals(false, vm.draft.lost)
        assertEquals("Black umbrella", vm.draft.name)
    }

    @Test
    fun aFailedSendKeepsItsDraftAndForgetsTheShortcut() {
        val vm = ReportWizardViewModel()
        vm.draft = vm.draft.copy(lost = true, name = "Silver bottle")
        vm.step = 4
        vm.busy = true
        vm.start(foundUmbrella)

        vm.failed("Sample error")
        assertFalse(vm.busy)
        assertEquals(4, vm.step)
        assertEquals("Silver bottle", vm.draft.name)

        // a later send goes through: the form is simply empty again
        assertFalse(vm.sent())
        assertTrue(vm.draft.pristine)
    }

    @Test
    fun queueAndFlushStopsOnOfflineAndRemovesSentReports() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val store = MemoryOfflineStore()
        val connectivity = ConnectivityMonitor(context)
        val repo = ReportRepository(storeProvider = { store }, connectivity = connectivity)

        val row1 = ReportRepository.reportRow(
            ReportDraft(
                lost = true,
                name = "Black umbrella",
                categoryId = "accessories",
                buildingId = "cics",
                floor = 2,
                happenedAt = Instant.parse("2026-11-25T07:00:00Z"),
            ),
            id = "r-1",
        )
        val row2 = row1.copy(id = "r-2", itemName = "Silver bottle")

        store.add(QueuedReport("user-a", "r-1", kotlinx.serialization.json.Json.encodeToString(row1), emptyList()))
        store.add(QueuedReport("user-a", "r-2", kotlinx.serialization.json.Json.encodeToString(row2), emptyList()))
        store.add(QueuedReport("user-b", "r-3", kotlinx.serialization.json.Json.encodeToString(row1.copy(id = "r-3")), emptyList()))

        var attempts = 0
        val sentFirstRun = repo.sendQueued(userId = "user-a", store = store) { r, _ ->
            attempts++
            if (r.id == "r-2") throw IOException("offline")
            SendReportResult(r.id, 0)
        }
        assertEquals(1, sentFirstRun)
        assertEquals(2, attempts)
        assertTrue(connectivity.offline.value)
        assertEquals(listOf("r-2"), store.queued("user-a").map { it.id })
        assertEquals(listOf("r-3"), store.queued("user-b").map { it.id })

        val sentSecondRun = repo.sendQueued(userId = "user-a", store = store) { r, _ ->
            SendReportResult(r.id, 0)
        }
        assertEquals(1, sentSecondRun)
        assertFalse(store.queued("user-a").isNotEmpty())
    }
}
