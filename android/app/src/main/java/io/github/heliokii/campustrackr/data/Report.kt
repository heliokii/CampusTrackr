package io.github.heliokii.campustrackr.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import java.util.UUID

const val MAX_PHOTOS = 3

data class ReportDraft(
    val lost: Boolean? = null,
    val name: String = "",
    val categoryId: String? = null,
    val description: String = "",
    val photos: List<ByteArray> = emptyList(),
    val buildingId: String? = null,
    val floor: Int? = null,
    val happenedAt: Instant = Instant.now(),
) {
    val pristine: Boolean
        get() = lost == null && name.isEmpty() && categoryId == null && description.isEmpty() && photos.isEmpty() && buildingId == null

    val floorToSave: Int?
        get() = if ((Places.buildingById(buildingId)?.levels ?: 0) == 1) 1 else floor
}

@Serializable
data class ReportInsertRow(
    val id: String,
    @SerialName("report_type") val reportType: String,
    @SerialName("item_name") val itemName: String,
    @SerialName("category_id") val categoryId: String,
    val description: String,
    @SerialName("building_id") val buildingId: String,
    val floor: Int,
    @SerialName("happened_at") val happenedAt: String,
)

data class SendReportResult(val id: String, val failedPhotos: Int)

class ReportRepository(
    private val storeProvider: () -> OfflineStore,
    private val connectivity: ConnectivityMonitor,
    /** Stands in for the backend in app tests. */
    private val remote: (suspend (ReportInsertRow, List<ByteArray>) -> SendReportResult)? = null,
    private val onSent: () -> Unit = {},
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val sendMutex = Mutex()

    private val _queuedCount = MutableStateFlow(0)
    val queuedCount: StateFlow<Int> = _queuedCount.asStateFlow()

    suspend fun refreshQueuedCount(
        userId: String? = if (Backend.isDemo) null else Backend.client.auth.currentUserOrNull()?.id,
    ) {
        _queuedCount.value = if (userId == null) 0 else runCatching { storeProvider().queued(userId).size }.getOrDefault(0)
    }

    suspend fun sendReport(row: ReportInsertRow, photos: List<ByteArray>): SendReportResult {
        remote?.let { send -> return send(row, photos).also { onSent() } }
        try {
            withTimeout(15_000L) {
                Backend.client.postgrest.from("items").insert(row)
            }
        } catch (e: PostgrestRestException) {
            if (e.code == "23505") return SendReportResult(row.id, failedPhotos = 0).also { onSent() }
            throw e
        }
        var failed = 0
        photos.forEachIndexed { i, bytes ->
            val path = "${row.id}/$i.webp"
            try {
                Backend.client.storage.from("item-photos").upload(path, bytes) {
                    contentType = ContentType("image", "webp")
                }
                Backend.client.postgrest.from("item_photos").insert(
                    buildJsonObject {
                        put("item_id", row.id)
                        put("path", path)
                        put("position", i)
                    }
                )
            } catch (_: Throwable) {
                failed++
            }
        }
        onSent()
        return SendReportResult(row.id, failed)
    }

    suspend fun queueReport(row: ReportInsertRow, photos: List<ByteArray>, userId: String? = null) {
        val uid = userId ?: Backend.client.auth.currentUserOrNull()!!.id
        storeProvider().add(
            QueuedReport(
                userId = uid,
                id = row.id,
                rowJson = json.encodeToString(row),
                photos = photos,
            )
        )
        _queuedCount.value = _queuedCount.value + 1
    }

    suspend fun sendQueued(
        userId: String? = if (Backend.isDemo) null else Backend.client.auth.currentUserOrNull()?.id,
        store: OfflineStore = storeProvider(),
        send: suspend (ReportInsertRow, List<ByteArray>) -> SendReportResult = ::sendReport,
    ): Int = sendMutex.withLock {
        if (userId == null) {
            _queuedCount.value = 0
            return@withLock 0
        }
        var sent = 0
        runCatching {
            val waiting = store.queued(userId)
            _queuedCount.value = waiting.size
            if (waiting.isEmpty()) return@withLock 0
            if (!Backend.isDemo) {
                val session = Backend.client.auth.currentSessionOrNull()
                if (session != null && session.expiresAt.toEpochMilliseconds() <= System.currentTimeMillis()) {
                    runCatching { Backend.client.auth.refreshCurrentSession() }
                }
            }
            for (r in waiting) {
                val row = json.decodeFromString<ReportInsertRow>(r.rowJson)
                try {
                    send(row, r.photos)
                } catch (e: Throwable) {
                    if (isOfflineError(e)) {
                        connectivity.setOffline(true)
                        break
                    }
                    continue
                }
                store.remove(r.id)
                sent++
                _queuedCount.value = (_queuedCount.value - 1).coerceAtLeast(0)
            }
        }
        sent
    }

    companion object {
        fun validateStep(d: ReportDraft, step: Int, now: Instant = Instant.now()): FieldErrors = buildMap {
            if (step == 1 || step == 4) {
                if (d.lost == null) put("type", "Pick lost or found.")
            }
            if (step == 2 || step == 4) {
                val name = d.name.trim()
                if (name.length < 2) {
                    put("name", "Name the item in a few words, like \"black umbrella\".")
                } else if (name.length > 120) {
                    put("name", "Keep the name under 120 characters.")
                }
                if (d.categoryId == null) put("category", "Pick the closest category.")
                if (d.description.trim().length > 2000) put("description", "Keep the description under 2,000 characters.")
            }
            if (step == 3 || step == 4) {
                val b = Places.buildingById(d.buildingId)
                val floor = d.floorToSave
                if (b == null) {
                    put("building", "Pick the building.")
                } else if (floor == null || floor < 1 || floor > b.levels) {
                    put("floor", "Pick the floor.")
                }
                if (d.happenedAt.isAfter(now.plusSeconds(60))) {
                    put("when", "That time hasn't happened yet.")
                }
            }
        }

        fun reportRow(d: ReportDraft, id: String = UUID.randomUUID().toString()): ReportInsertRow = ReportInsertRow(
            id = id,
            reportType = if (d.lost == true) "lost" else "found",
            itemName = d.name.trim(),
            categoryId = d.categoryId!!,
            description = d.description.trim(),
            buildingId = d.buildingId!!,
            floor = d.floorToSave!!,
            happenedAt = d.happenedAt.toString(),
        )
    }
}
