package io.github.heliokii.campustrackr.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import kotlin.time.Duration.Companion.hours

enum class ClaimStatus { PENDING, APPROVED, REJECTED }

@Serializable
data class ClaimRow(
    val id: String,
    @SerialName("item_id") val itemId: String,
    val proof: String,
    @SerialName("proof_path") val proofPath: String? = null,
    val status: String,
    @SerialName("reject_reason") val rejectReason: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("decided_at") val decidedAt: String? = null,
    val items: ItemRow? = null,
)

data class Claim(
    val id: String,
    val itemId: String,
    val proof: String,
    val proofPath: String? = null,
    val status: ClaimStatus,
    val rejectReason: String? = null,
    val createdAt: Instant,
    val decidedAt: Instant? = null,
    val item: Item? = null,
) {
    companion object {
        fun fromRow(r: ClaimRow, photoUrl: ((String) -> String)? = null): Claim = Claim(
            id = r.id,
            itemId = r.itemId,
            proof = r.proof,
            proofPath = r.proofPath,
            status = when (r.status) {
                "approved" -> ClaimStatus.APPROVED
                "rejected" -> ClaimStatus.REJECTED
                else -> ClaimStatus.PENDING
            },
            rejectReason = r.rejectReason,
            createdAt = Format.parseInstant(r.createdAt),
            decidedAt = r.decidedAt?.let(Format::parseInstant),
            item = r.items?.let { if (photoUrl == null) Item.fromRow(it) else Item.fromRow(it, photoUrl) },
        )
    }
}

data class Viewer(
    val mine: Boolean,
    val claim: Claim?,
    val finderConfirmed: Boolean = false,
    val ownerConfirmed: Boolean = false,
)
data class Dashboard(val received: List<Claim>, val mine: List<Claim>, val reports: List<Item>)
data class SubmitClaimResult(val id: String, val photoFailed: Boolean)

@Serializable
private data class IdOnlyRow(val id: String)

@Serializable
private data class ReturnRow(
    @SerialName("finder_confirmed_at") val finderConfirmedAt: String? = null,
    @SerialName("owner_confirmed_at") val ownerConfirmedAt: String? = null,
)

private const val CLAIM_COLUMNS = "id, item_id, proof, proof_path, status, reject_reason, created_at, decided_at, items($ITEM_COLUMNS)"

/** The claim calls the screens make; tests swap in a fake through the app container. */
interface ClaimsSource {
    suspend fun submitClaim(itemId: String, proof: String, photo: ByteArray?): SubmitClaimResult
    suspend fun viewerOf(itemId: String): Viewer
    suspend fun loadDashboard(): Dashboard
    suspend fun decideClaim(id: String, approve: Boolean, reason: String = "")
}

object ClaimsRepository : ClaimsSource {
    fun validateProof(proof: String): String? {
        val text = proof.trim()
        if (text.length < 10) return "Add a detail that isn't in the photo, like a mark or a sticker."
        if (text.length > 2000) return "Keep it under 2,000 characters."
        return null
    }

    fun claimTaken(error: Throwable): Boolean =
        error is PostgrestRestException && (error.code == "42501" || error.code == "23505")

    override suspend fun submitClaim(itemId: String, proof: String, photo: ByteArray?): SubmitClaimResult {
        val row = Backend.client.postgrest.from("claims").insert(
            buildJsonObject {
                put("item_id", itemId)
                put("proof", proof.trim())
            }
        ) {
            select(Columns.list("id"))
        }.decodeSingle<IdOnlyRow>()

        val id = row.id
        if (photo == null) return SubmitClaimResult(id, photoFailed = false)
        val path = "$id/0.webp"
        return try {
            Backend.client.storage.from("proofs").upload(path, photo) {
                contentType = ContentType("image", "webp")
            }
            Backend.client.postgrest.from("claims").update(
                buildJsonObject { put("proof_path", path) }
            ) {
                filter { eq("id", id) }
            }
            SubmitClaimResult(id, photoFailed = false)
        } catch (_: Throwable) {
            SubmitClaimResult(id, photoFailed = true)
        }
    }

    override suspend fun viewerOf(itemId: String): Viewer = coroutineScope {
        val mineDeferred = async {
            Backend.client.postgrest.rpc("owns_item", buildJsonObject { put("item", itemId) }).decodeAs<Boolean>()
        }
        val claimDeferred = async {
            Backend.client.postgrest.from("claims").select(Columns.raw(CLAIM_COLUMNS)) {
                filter { eq("item_id", itemId) }
                order("created_at", Order.DESCENDING)
                limit(1)
            }.decodeSingleOrNull<ClaimRow>()
        }
        val mine = mineDeferred.await()
        val row = claimDeferred.await()
        val claim = row?.let { Claim.fromRow(it) }
        // only the chat's two people can read this row
        val handover = claim?.takeIf { it.status == ClaimStatus.APPROVED }?.let {
            Backend.client.postgrest.from("conversations")
                .select(Columns.list("finder_confirmed_at", "owner_confirmed_at")) {
                    filter { eq("claim_id", it.id) }
                }.decodeSingleOrNull<ReturnRow>()
        }
        Viewer(
            mine = mine,
            claim = claim,
            finderConfirmed = handover?.finderConfirmedAt != null,
            ownerConfirmed = handover?.ownerConfirmedAt != null,
        )
    }

    override suspend fun loadDashboard(): Dashboard = coroutineScope {
        val me = Backend.client.auth.currentUserOrNull()!!.id
        val reportRows = Backend.client.postgrest.rpc("my_items") {
            select(Columns.raw(ITEM_COLUMNS))
        }.decodeList<ItemRow>()
        val reports = reportRows.map { Item.fromRow(it) }
        val ids = reports.map { it.id }

        val receivedDeferred = async {
            if (ids.isEmpty()) {
                emptyList()
            } else {
                Backend.client.postgrest.from("claims").select(Columns.raw(CLAIM_COLUMNS)) {
                    filter { isIn("item_id", ids) }
                    order("created_at", Order.DESCENDING)
                }.decodeList<ClaimRow>()
            }
        }
        val mineDeferred = async {
            Backend.client.postgrest.from("claims").select(Columns.raw(CLAIM_COLUMNS)) {
                filter { eq("claimant_id", me) }
                order("created_at", Order.DESCENDING)
            }.decodeList<ClaimRow>()
        }

        Dashboard(
            received = receivedDeferred.await().map { Claim.fromRow(it) },
            mine = mineDeferred.await().map { Claim.fromRow(it) },
            reports = reports,
        )
    }

    override suspend fun decideClaim(id: String, approve: Boolean, reason: String) {
        val changed = Backend.client.postgrest.from("claims").update(
            buildJsonObject {
                put("status", if (approve) "approved" else "rejected")
                if (!approve && reason.trim().isNotEmpty()) put("reject_reason", reason.trim())
            }
        ) {
            filter { eq("id", id) }
            select(Columns.list("id"))
        }.decodeList<IdOnlyRow>()
        check(changed.isNotEmpty()) { "claim $id was not updated" }
    }

    suspend fun proofUrl(path: String): String =
        Backend.client.storage.from("proofs").createSignedUrl(path, 1.hours)
}
