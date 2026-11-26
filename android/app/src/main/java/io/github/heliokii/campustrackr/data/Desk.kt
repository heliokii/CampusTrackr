package io.github.heliokii.campustrackr.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant

enum class DeskStatus { ON_SHELF, TO_RELEASE, RELEASED }

@Serializable
data class DeskItemNested(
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
    val claims: List<ClaimRow> = emptyList(),
)

@Serializable
data class DeskItemRow(
    val shelf: String,
    @SerialName("logged_at") val loggedAt: String,
    @SerialName("released_at") val releasedAt: String? = null,
    @SerialName("released_by") val releasedBy: String? = null,
    val items: DeskItemNested,
)

data class DeskItem(
    val item: Item,
    val shelf: String,
    val loggedAt: Instant,
    val releasedAt: Instant? = null,
    val releasedByMe: Boolean = false,
    val claims: List<Claim> = emptyList(),
) {
    val latest: Claim? get() = claims.firstOrNull()

    val status: DeskStatus
        get() = when {
            releasedAt != null -> DeskStatus.RELEASED
            latest?.status == ClaimStatus.APPROVED -> DeskStatus.TO_RELEASE
            else -> DeskStatus.ON_SHELF
        }

    companion object {
        fun fromRow(r: DeskItemRow, me: String): DeskItem {
            val nested = r.items
            val item = Item.fromRow(
                ItemRow(
                    id = nested.id,
                    reportType = nested.reportType,
                    itemName = nested.itemName,
                    categoryId = nested.categoryId,
                    description = nested.description,
                    buildingId = nested.buildingId,
                    floor = nested.floor,
                    happenedAt = nested.happenedAt,
                    status = nested.status,
                    createdAt = nested.createdAt,
                    itemPhotos = nested.itemPhotos,
                )
            )
            val claims = nested.claims.map { Claim.fromRow(it) }.sortedByDescending { it.createdAt }
            return DeskItem(
                item = item,
                shelf = r.shelf,
                loggedAt = Format.parseInstant(r.loggedAt),
                releasedAt = r.releasedAt?.let(Format::parseInstant),
                releasedByMe = r.releasedBy == me,
                claims = claims,
            )
        }
    }
}

data class Desk(val staff: Boolean, val items: List<DeskItem>)

object DeskRepository {
    suspend fun isStaff(): Boolean = Backend.client.postgrest.rpc("is_staff").decodeAs<Boolean>()

    suspend fun loadDesk(): Desk {
        val me = Backend.client.auth.currentUserOrNull()!!.id
        if (!isStaff()) return Desk(staff = false, items = emptyList())
        val cols = "shelf, logged_at, released_at, released_by, items($ITEM_COLUMNS, claims(id, item_id, proof, proof_path, status, reject_reason, created_at, decided_at))"
        val rows = Backend.client.postgrest.from("desk_items").select(Columns.raw(cols)) {
            order("logged_at", Order.DESCENDING)
        }.decodeList<DeskItemRow>()
        return Desk(staff = true, items = rows.map { DeskItem.fromRow(it, me) })
    }

    fun validateShelf(shelf: String): String? {
        val text = shelf.trim()
        if (text.isEmpty()) return "Add where it is kept, like \"B-04\" or \"Box 3\"."
        if (text.length > 40) return "Keep it under 40 characters."
        return null
    }

    suspend fun logSurrendered(
        reportRepo: ReportRepository,
        row: ReportInsertRow,
        photos: List<ByteArray>,
        shelf: String,
    ): SendReportResult {
        val filed = reportRepo.sendReport(row, photos)
        try {
            Backend.client.postgrest.from("desk_items").insert(
                buildJsonObject {
                    put("item_id", filed.id)
                    put("shelf", shelf.trim())
                }
            )
        } catch (e: PostgrestRestException) {
            if (e.code != "23505") throw e
        }
        return filed
    }

    suspend fun releaseItem(itemId: String) {
        Backend.client.postgrest.rpc("release_item", buildJsonObject { put("item", itemId) })
    }
}
