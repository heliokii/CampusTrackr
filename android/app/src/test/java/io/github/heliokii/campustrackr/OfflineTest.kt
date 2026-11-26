package io.github.heliokii.campustrackr

import io.github.heliokii.campustrackr.data.ConnectivityMonitor
import io.github.heliokii.campustrackr.data.ItemRow
import io.github.heliokii.campustrackr.data.ItemsRepository
import io.github.heliokii.campustrackr.data.OfflineStore
import io.github.heliokii.campustrackr.data.QueuedReport
import io.github.heliokii.campustrackr.data.ReportRepository
import io.github.heliokii.campustrackr.data.SavedCatalog
import io.github.heliokii.campustrackr.data.SqliteOfflineStore
import io.github.heliokii.campustrackr.data.isOfflineError
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.IOException
import java.time.Instant

private class FakeCatalogStore : OfflineStore {
    @Volatile
    var catalog: SavedCatalog? = null
    val reports = mutableListOf<QueuedReport>()

    override suspend fun loadCatalog(): SavedCatalog? = catalog
    override suspend fun saveCatalog(rowsJson: String, at: Instant) {
        catalog = SavedCatalog(at, rowsJson)
    }

    override suspend fun queued(userId: String): List<QueuedReport> = reports.filter { it.userId == userId }
    override suspend fun add(report: QueuedReport) {
        reports.add(report)
    }

    override suspend fun remove(id: String) {
        reports.removeAll { it.id == id }
    }
}

private fun sampleRow(id: String, name: String = "Green water bottle") = ItemRow(
    id = id,
    reportType = "found",
    itemName = name,
    categoryId = "bottles",
    description = "",
    buildingId = "cics",
    floor = 3,
    happenedAt = "2026-11-20T01:00:00Z",
    status = "active",
    createdAt = "2026-11-20T01:30:00Z",
)

@RunWith(RobolectricTestRunner::class)
class OfflineTest {
    @Test
    fun sqliteOfflineStorePersistsCatalogAndQueuedReportsWithPhotos() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val store = SqliteOfflineStore(context)

        val savedAt = Instant.parse("2026-11-21T01:42:00Z")
        val rowsJson = Json.encodeToString(listOf(sampleRow("item-1")))
        store.saveCatalog(rowsJson, savedAt)
        val loaded = store.loadCatalog()
        assertNotNull(loaded)
        assertEquals(savedAt.toEpochMilli(), loaded!!.savedAt.toEpochMilli())
        assertEquals(rowsJson, loaded.rowsJson)

        val p0 = byteArrayOf(1, 2, 3)
        val p1 = byteArrayOf(4, 5, 6)
        store.add(QueuedReport(userId = "ana", id = "rep-1", rowJson = """{"id":"rep-1"}""", photos = listOf(p0, p1)))
        store.add(QueuedReport(userId = "ben", id = "rep-2", rowJson = """{"id":"rep-2"}""", photos = emptyList()))

        val anaQueued = store.queued("ana")
        assertEquals(1, anaQueued.size)
        assertEquals("rep-1", anaQueued.first().id)
        assertEquals(2, anaQueued.first().photos.size)
        assertArrayEquals(p0, anaQueued.first().photos[0])
        assertArrayEquals(p1, anaQueued.first().photos[1])

        store.remove("rep-1")
        assertTrue(store.queued("ana").isEmpty())
        assertEquals(1, store.queued("ben").size)
    }

    @Test
    fun loadOpenItemsFallsBackToCachedCatalogOnNetworkOrTimeoutError() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val connectivity = ConnectivityMonitor(context)
        val store = FakeCatalogStore()
        val repo = ItemsRepository(storeProvider = { store }, connectivity = connectivity)

        connectivity.setOffline(true)
        val live = repo.loadOpenItems(
            fetch = { listOf(sampleRow("live-1")) },
            store = store,
            connectivity = connectivity,
        )
        assertEquals(listOf("live-1"), live.map { it.id })
        assertFalse(connectivity.offline.value)
        assertNotNull(repo.itemsLoadedAt)

        // The live load saves in the background; let that land before replacing what it saved.
        while (store.catalog == null) Thread.sleep(1)
        val cachedAt = Instant.parse("2026-11-20T01:42:00Z")
        store.catalog = SavedCatalog(cachedAt, Json.encodeToString(listOf(sampleRow("cached-a"), sampleRow("cached-b"))))

        val fromIo = repo.loadOpenItems(
            fetch = { throw IOException("Failed host lookup") },
            store = store,
            connectivity = connectivity,
        )
        assertEquals(listOf("cached-a", "cached-b"), fromIo.map { it.id })
        assertTrue(connectivity.offline.value)
        assertEquals(cachedAt, repo.itemsLoadedAt)

        val fromTimeout = repo.loadOpenItems(
            fetch = {
                withTimeout(1) { delay(50) }
                emptyList()
            },
            store = store,
            connectivity = connectivity,
        )
        assertEquals(listOf("cached-a", "cached-b"), fromTimeout.map { it.id })

        var parseFailed = false
        try {
            repo.loadOpenItems(
                fetch = {
                    listOf(
                        ItemRow(
                            id = "bad-date",
                            reportType = "found",
                            itemName = "Bad date",
                            categoryId = "bottles",
                            description = "",
                            buildingId = "cics",
                            floor = 1,
                            happenedAt = "not-a-timestamp",
                            status = "active",
                            createdAt = "not-a-timestamp",
                        )
                    )
                },
                store = store,
                connectivity = connectivity,
            )
        } catch (_: java.time.format.DateTimeParseException) {
            parseFailed = true
        }
        assertTrue(parseFailed)
        assertFalse(isOfflineError(java.time.format.DateTimeParseException("bad", "x", 0)))
        assertFalse(isOfflineError(IllegalStateException("bug")))
        assertTrue(isOfflineError(RuntimeException("wrapped", IOException("socket closed"))))

        store.catalog = null
        var threw = false
        try {
            repo.loadOpenItems(
                fetch = { throw IOException("offline") },
                store = store,
                connectivity = connectivity,
            )
        } catch (_: IOException) {
            threw = true
        }
        assertTrue(threw)
    }

    @Test
    fun refreshQueuedCountReflectsUserQueueEvenWhileOffline() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val store = FakeCatalogStore()
        store.add(QueuedReport("ana", "q-1", "{}", emptyList()))
        store.add(QueuedReport("ana", "q-2", "{}", emptyList()))
        store.add(QueuedReport("ben", "q-3", "{}", emptyList()))

        val repo = ReportRepository(storeProvider = { store }, connectivity = ConnectivityMonitor(context))
        repo.refreshQueuedCount(userId = "ana")
        assertEquals(2, repo.queuedCount.value)
        repo.refreshQueuedCount(userId = null)
        assertEquals(0, repo.queuedCount.value)
    }

    @Test
    fun offlineBannerTextMatchesDesignSpec() {
        val now = Instant.parse("2026-11-21T05:00:00Z")
        assertEquals(
            "Searching items saved on this phone, last updated 9:42 AM.",
            ConnectivityMonitor.offlineText(Instant.parse("2026-11-21T01:42:00Z"), now = now, demo = false),
        )
        assertEquals(
            "Searching items saved on this phone, last updated Nov 20, 9:42 AM.",
            ConnectivityMonitor.offlineText(Instant.parse("2026-11-20T01:42:00Z"), now = now, demo = false),
        )
        assertEquals(
            "Nothing saved on this phone yet. Reports load once you're back online.",
            ConnectivityMonitor.offlineText(null, demo = false),
        )
        assertEquals(
            "Searching the sample reports on this phone.",
            ConnectivityMonitor.offlineText(null, demo = true),
        )
    }
}
