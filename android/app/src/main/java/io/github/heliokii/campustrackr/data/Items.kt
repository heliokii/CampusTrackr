package io.github.heliokii.campustrackr.data

import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.time.Instant

enum class ItemStatus { ACTIVE, PENDING_CLAIM, RESOLVED, ARCHIVED }

@Serializable
data class ItemPhotoRow(
    val path: String,
    val position: Int = 0,
)

@Serializable
data class ItemRow(
    val id: String,
    @SerialName("report_type") val reportType: String,
    @SerialName("item_name") val itemName: String,
    @SerialName("category_id") val categoryId: String,
    val description: String? = null,
    @SerialName("building_id") val buildingId: String,
    val floor: Int,
    @SerialName("happened_at") val happenedAt: String,
    val status: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("item_photos") val itemPhotos: List<ItemPhotoRow> = emptyList(),
)

data class Item(
    val id: String,
    val lost: Boolean,
    val name: String,
    val categoryId: String,
    val description: String,
    val buildingId: String,
    val floor: Int,
    val happenedAt: Instant,
    val createdAt: Instant,
    val status: ItemStatus,
    val photos: List<String> = emptyList(),
) {
    val open: Boolean get() = status == ItemStatus.ACTIVE || status == ItemStatus.PENDING_CLAIM

    companion object {
        fun fromRow(
            r: ItemRow,
            photoUrl: (String) -> String = { path -> Backend.client.storage.from("item-photos").publicUrl(path) },
        ): Item {
            val sortedPhotos = r.itemPhotos.sortedBy { it.position }
            return Item(
                id = r.id,
                lost = r.reportType == "lost",
                name = r.itemName,
                categoryId = r.categoryId,
                description = r.description ?: "",
                buildingId = r.buildingId,
                floor = r.floor,
                happenedAt = Format.parseInstant(r.happenedAt),
                createdAt = Format.parseInstant(r.createdAt),
                status = when (r.status) {
                    "pending_claim" -> ItemStatus.PENDING_CLAIM
                    "resolved" -> ItemStatus.RESOLVED
                    "archived" -> ItemStatus.ARCHIVED
                    else -> ItemStatus.ACTIVE
                },
                photos = sortedPhotos.map { photoUrl(it.path) },
            )
        }
    }
}

const val ITEM_COLUMNS =
    "id, report_type, item_name, category_id, description, building_id, floor, happened_at, status, created_at, item_photos(path, position)"

fun isOfflineError(e: Throwable): Boolean {
    var cur: Throwable? = e
    var hops = 0
    while (cur != null && hops < 16) {
        if (cur is IOException || cur is TimeoutCancellationException || cur is HttpRequestException) {
            return true
        }
        cur = cur.cause
        hops++
    }
    return false
}

class ItemsRepository(
    private val storeProvider: () -> OfflineStore,
    private val connectivity: ConnectivityMonitor,
    private val demoItems: () -> List<Item> = { DemoItems.items },
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var cache: Deferred<List<Item>>? = null

    @Volatile
    var itemsLoadedAt: Instant? = null
        private set

    suspend fun listItems(refresh: Boolean = false): List<Item> {
        if (Backend.isDemo) return demoItems()
        if (!refresh) {
            cache?.let { existing ->
                return existing.await()
            }
        }
        val deferred = scope.async { fetchItems() }
        cache = deferred
        return try {
            deferred.await()
        } catch (t: Throwable) {
            if (cache === deferred) cache = null
            throw t
        }
    }

    private suspend fun fetchItems(): List<Item> = loadOpenItems(
        fetch = {
            Backend.client.postgrest.from("items").select(Columns.raw(ITEM_COLUMNS)) {
                filter { isIn("status", listOf("active", "pending_claim")) }
                order("created_at", Order.DESCENDING)
                limit(500)
            }.decodeList<ItemRow>()
        },
        store = storeProvider(),
        connectivity = connectivity,
        json = json,
        onLoadedAt = { itemsLoadedAt = it },
    )

    suspend fun loadOpenItems(
        fetch: suspend () -> List<ItemRow>,
        store: OfflineStore,
        connectivity: ConnectivityMonitor,
        json: Json = this.json,
        onLoadedAt: (Instant) -> Unit = { itemsLoadedAt = it },
    ): List<Item> {
        return try {
            val rows = withTimeout(10_000L) { fetch() }
            val items = rows.map { Item.fromRow(it) }
            val at = Instant.now()
            onLoadedAt(at)
            connectivity.setOffline(false)
            scope.launch {
                runCatching { store.saveCatalog(json.encodeToString(rows), at) }
            }
            items
        } catch (e: Throwable) {
            if (!isOfflineError(e)) throw e
            val saved = runCatching { store.loadCatalog() }.getOrNull() ?: throw e
            onLoadedAt(saved.savedAt)
            connectivity.setOffline(true)
            json.decodeFromString<List<ItemRow>>(saved.rowsJson).map { Item.fromRow(it) }
        }
    }

    suspend fun getItem(id: String): Item? {
        if (Backend.isDemo) return demoItems().firstOrNull { it.id == id }
        return try {
            val row = withTimeout(10_000L) {
                Backend.client.postgrest.from("items").select(Columns.raw(ITEM_COLUMNS)) {
                    filter { eq("id", id) }
                }.decodeSingleOrNull<ItemRow>()
            }
            row?.let { Item.fromRow(it) }
        } catch (e: PostgrestRestException) {
            if (e.code == "22P02") return null
            throw e
        } catch (e: Throwable) {
            listItems().firstOrNull { it.id == id } ?: throw e
        }
    }

    companion object {
        /**
         * Who still has to confirm a return, as the viewer reads it: "you", "owner" or "finder", so nobody is told to
         * wait for their own role. Null unless exactly one side has confirmed.
         */
        fun waitingOn(status: ItemStatus, finderConfirmed: Boolean, ownerConfirmed: Boolean, viewerIsFinder: Boolean): String? = when {
            status == ItemStatus.RESOLVED || finderConfirmed == ownerConfirmed -> null
            !(if (viewerIsFinder) finderConfirmed else ownerConfirmed) -> "you"
            finderConfirmed -> "owner"
            else -> "finder"
        }

        /** [waitingOn] is "you", "owner" or "finder". */
        fun waitingText(waitingOn: String): String =
            "Waiting for ${if (waitingOn == "you") "you" else "the $waitingOn"} to confirm"

        /** The current step in returnSteps(waitingOn): waiting adds one between Approved and Returned. */
        fun returnStep(status: ItemStatus, claim: ClaimStatus? = null, waitingOn: String? = null): Int = when {
            status == ItemStatus.RESOLVED || waitingOn != null -> 4
            claim == ClaimStatus.APPROVED -> 3
            status == ItemStatus.PENDING_CLAIM -> 2
            else -> 1
        }

        /** The status in words, from the same step as the Return Path. [claim] is the claim this person can see. */
        fun statusText(item: Item, claim: ClaimStatus? = null, waitingOn: String? = null): String {
            if (item.status == ItemStatus.ARCHIVED) return "Archived"
            if (waitingOn != null) return waitingText(waitingOn)
            return when (returnStep(item.status, claim)) {
                4 -> "Returned"
                3 -> "Claim approved"
                2 -> "Claim pending"
                else -> if (item.lost) "Still missing" else "Waiting for its owner"
            }
        }

        fun shareText(item: Item): String {
            val place = Format.placeShort(Places.buildingById(item.buildingId), item.floor)
            return if (item.lost) {
                "Lost: ${item.name}, around $place. Seen it? Report it on CampusTrackr."
            } else {
                "Found: ${item.name}, at $place. Is it yours? Search for it on CampusTrackr."
            }
        }
    }
}
