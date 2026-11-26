package io.github.heliokii.campustrackr.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.PostgresChangeFilter
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.util.UUID

/** The app-wide "something changed": screens reload when [version] moves. */
class ChangeSignal {
    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    fun fire() = _version.update { it + 1 }
}

/** Realtime changes of one kind in the public schema; cancelling the collection drops the subscription. */
inline fun <reified T : PostgresAction> SupabaseClient.rowChanges(
    noinline configure: PostgresChangeFilter.() -> Unit,
): Flow<Unit> = flow {
    // A name of its own: the client lives as long as the process, and an already joined channel
    // handed back by name refuses new listeners.
    val channel = channel("changes:${UUID.randomUUID()}")
    val changes = channel.postgresChangeFlow<T>(schema = "public", filter = configure)
    try {
        channel.subscribe()
        emitAll(changes.map { })
    } finally {
        withContext(NonCancellable) { runCatching { realtime.removeChannel(channel) } }
    }
}

/** Where the other side's changes come from. Notifications have their own source, behind the bell. */
fun interface RemoteChanges {
    fun changes(userId: String?): Flow<Unit>
}

class SupabaseRemoteChanges(private val client: () -> SupabaseClient = { Backend.client }) : RemoteChanges {
    override fun changes(userId: String?): Flow<Unit> {
        // Claims, handovers and messages are for signed-in people (RLS narrows them). Never items: Realtime may not apply
        // column grants, so a report row could carry reporter_id. Browse polls for reports instead.
        if (Backend.isDemo || userId == null) return emptyFlow()
        // messages: a new one brings a hidden chat back to the list (0005 publishes it)
        val tables = listOf("claims", "conversations", "messages")
        // A channel each: a table the project hasn't published fails alone.
        return tables.map { name -> client().rowChanges<PostgresAction> { table = name }.catch { } }.merge()
    }
}

/** Fires [changes] after each of this student's own successful claim writes. */
fun ClaimsSource.signalling(changes: ChangeSignal): ClaimsSource {
    val source = this
    return object : ClaimsSource by source {
        override suspend fun submitClaim(itemId: String, proof: String, photo: ByteArray?) =
            source.submitClaim(itemId, proof, photo).also { changes.fire() }

        override suspend fun decideClaim(id: String, approve: Boolean, reason: String) {
            source.decideClaim(id, approve, reason)
            changes.fire()
        }
    }
}

/** The same for the return and for hiding: confirming, hiding and undoing all change what screens show. */
fun ChatSource.signalling(changes: ChangeSignal): ChatSource {
    val source = this
    return object : ChatSource by source {
        override suspend fun confirmReturn(claimId: String, lostIds: List<String>) =
            source.confirmReturn(claimId, lostIds).also { changes.fire() }

        override suspend fun withdrawReturn(claimId: String) {
            source.withdrawReturn(claimId)
            changes.fire()
        }

        override suspend fun hideChat(claimId: String) {
            source.hideChat(claimId)
            changes.fire()
        }

        override suspend fun unhideChat(claimId: String) {
            source.unhideChat(claimId)
            changes.fire()
        }
    }
}

/** Deleting the account takes this student's reports and claims with it. */
fun AccountSource.signalling(changes: ChangeSignal): AccountSource {
    val source = this
    return object : AccountSource by source {
        override suspend fun deleteAccount() {
            source.deleteAccount()
            changes.fire()
        }
    }
}
