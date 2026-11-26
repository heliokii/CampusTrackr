package io.github.heliokii.campustrackr.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.storage.storage
import io.ktor.client.plugins.ClientRequestException
import io.ktor.http.ContentType
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.time.Duration.Companion.hours

data class Account(
    val name: String,
    val email: String,
    val avatarPath: String? = null,
    val reports: Int = 0,
    val returned: Int = 0,
    val claims: Int = 0,
    val staff: Boolean = false,
)

@Serializable
private data class ProfileRow(
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("avatar_path") val avatarPath: String? = null,
)

/** What the Account screen needs from the backend; app tests fake it. */
interface AccountSource {
    suspend fun loadAccount(): Account
    suspend fun uploadAvatar(webp: ByteArray): String
    suspend fun avatarUrl(path: String): String
    suspend fun deleteAccount()
}

class AccountRepository(private val storeProvider: () -> OfflineStore) : AccountSource {
    override suspend fun loadAccount(): Account = coroutineScope {
        val user = Backend.client.auth.currentUserOrNull()!!

        val profileDeferred = async {
            Backend.client.postgrest.from("profiles").select(Columns.list("full_name", "avatar_path")) {
                filter { eq("id", user.id) }
            }.decodeSingle<ProfileRow>()
        }
        val dashboardDeferred = async { ClaimsRepository.loadDashboard() }
        val staffDeferred = async { DeskRepository.isStaff() }

        val profile = profileDeferred.await()
        val dashboard = dashboardDeferred.await()
        val staff = staffDeferred.await()

        Account(
            name = profile.fullName ?: "",
            email = user.email ?: "",
            avatarPath = profile.avatarPath,
            reports = dashboard.reports.size,
            returned = returnedCount(dashboard),
            claims = dashboard.mine.size,
            staff = staff,
        )
    }

    override suspend fun uploadAvatar(webp: ByteArray): String {
        val me = Backend.client.auth.currentUserOrNull()!!.id
        val path = "$me/avatar.webp"
        Backend.client.storage.from("avatars").upload(path, webp) {
            upsert = true
            contentType = ContentType("image", "webp")
        }
        Backend.client.postgrest.from("profiles").update(
            buildJsonObject { put("avatar_path", path) }
        ) {
            filter { eq("id", me) }
        }
        return path
    }

    override suspend fun avatarUrl(path: String): String =
        Backend.client.storage.from("avatars").createSignedUrl(path, 1.hours)

    override suspend fun deleteAccount() {
        val me = Backend.client.auth.currentUserOrNull()!!.id
        Backend.client.functions.invoke("delete-account")
        runCatching {
            val store = storeProvider()
            for (r in store.queued(me)) {
                store.remove(r.id)
            }
        }
    }

    companion object {
        fun initials(name: String): String =
            name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
                .mapNotNull { w ->
                    val cp = w.codePoints().findFirst()
                    if (cp.isPresent) String(Character.toChars(Character.toUpperCase(cp.asInt))) else null
                }.joinToString("")

        // A lost report only resolves with a return counted on its claim, so it isn't counted again.
        fun returnedCount(d: Dashboard): Int =
            d.reports.count { !it.lost && it.status == ItemStatus.RESOLVED } +
                d.mine.count { it.status == ClaimStatus.APPROVED && it.item?.status == ItemStatus.RESOLVED }

        fun deskAccountRefused(error: Throwable): Boolean =
            error is ClientRequestException && error.response.status.value == 409
    }
}
