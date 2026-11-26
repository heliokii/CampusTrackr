package io.github.heliokii.campustrackr.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant

enum class NotificationKind { CLAIM_RECEIVED, CLAIM_APPROVED, CLAIM_REJECTED, RETURN_CONFIRMED, RETURNED }

@Serializable
data class NotificationItemRef(@SerialName("item_name") val itemName: String? = null)

@Serializable
data class NotificationClaimRef(@SerialName("claimant_id") val claimantId: String)

@Serializable
data class NotificationRow(
    val id: String,
    val kind: String,
    @SerialName("item_id") val itemId: String,
    @SerialName("read_at") val readAt: String? = null,
    @SerialName("created_at") val createdAt: String,
    val items: NotificationItemRef? = null,
    @SerialName("user_id") val userId: String? = null,
    val claims: NotificationClaimRef? = null,
)

data class AppNotification(
    val id: String,
    val kind: NotificationKind,
    val itemId: String,
    val createdAt: Instant,
    val itemName: String? = null,
    val read: Boolean = false,
    /** The other person on the claim, "finder" or "owner"; null when the row has no claim. */
    val other: String? = null,
) {
    val asRead: AppNotification get() = copy(read = true)

    companion object {
        fun fromRow(r: NotificationRow): AppNotification = AppNotification(
            id = r.id,
            kind = when (r.kind) {
                "claim_approved" -> NotificationKind.CLAIM_APPROVED
                "claim_rejected" -> NotificationKind.CLAIM_REJECTED
                "return_confirmed" -> NotificationKind.RETURN_CONFIRMED
                "returned" -> NotificationKind.RETURNED
                else -> NotificationKind.CLAIM_RECEIVED
            },
            itemId = r.itemId,
            itemName = r.items?.itemName,
            read = r.readAt != null,
            createdAt = Format.parseInstant(r.createdAt),
            // the claimant is the owner, so a notification to them is about the finder
            other = r.claims?.let { if (it.claimantId == r.userId) "finder" else "owner" },
        )

        fun notificationText(n: AppNotification): String {
            val name = n.itemName ?: "a report"
            return when (n.kind) {
                NotificationKind.CLAIM_RECEIVED -> "Someone claimed $name. Check their proof."
                NotificationKind.CLAIM_APPROVED -> "Your claim on $name was approved."
                NotificationKind.CLAIM_REJECTED -> "Your claim on $name wasn't approved."
                NotificationKind.RETURN_CONFIRMED ->
                    "The ${n.other ?: "other person"} confirmed the return of $name. Confirm it too."
                NotificationKind.RETURNED -> "Both sides confirmed the return of $name."
            }
        }
    }
}

/** Where the bell's rows come from. */
interface NotificationSource {
    suspend fun fetch(): List<AppNotification>

    /** Emits when a notification is written for [userId]; cancelling the collection drops the subscription. */
    fun inserts(userId: String): Flow<Unit>

    suspend fun markAllRead()
}

class SupabaseNotificationSource(private val client: () -> SupabaseClient = { Backend.client }) : NotificationSource {
    override suspend fun fetch(): List<AppNotification> =
        client().postgrest.from("notifications")
            .select(Columns.raw("id, kind, item_id, read_at, created_at, user_id, items(item_name), claims(claimant_id)")) {
                order("created_at", Order.DESCENDING)
                limit(50)
            }.decodeList<NotificationRow>()
            .map { AppNotification.fromRow(it) }

    override fun inserts(userId: String): Flow<Unit> = flow {
        emitAll(
            client().rowChanges<PostgresAction.Insert> {
                table = "notifications"
                filter("user_id", FilterOperator.EQ, userId)
            },
        )
    }

    override suspend fun markAllRead() {
        client().postgrest.from("notifications").update(
            buildJsonObject { put("read_at", Instant.now().toString()) }
        ) {
            filter { exact("read_at", null) }
        }
    }
}

/** The bell's state for whoever is signed in: follows [userId] across sign-in, sign-out and account switches. */
class NotificationsController(
    userId: StateFlow<String?>,
    private val source: NotificationSource = SupabaseNotificationSource(),
    changes: ChangeSignal = ChangeSignal(),
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _items = MutableStateFlow<List<AppNotification>>(emptyList())
    val items: StateFlow<List<AppNotification>> = _items.asStateFlow()

    private val _announcement = MutableStateFlow("")

    /** The latest news for a screen reader: what arrived after this account's first load. */
    val announcement: StateFlow<String> = _announcement.asStateFlow()
    private var seen: Set<String>? = null // null until that first load

    init {
        scope.launch {
            // a new account cancels the previous one's block, and with it that account's subscription
            userId.collectLatest { uid ->
                _items.value = emptyList()
                _announcement.value = ""
                seen = null
                if (uid != null) {
                    coroutineScope {
                        // loads now, then on every change; a new notification is one for the whole app
                        launch { changes.version.collect { load() } }
                        source.inserts(uid).catch { }.collect { changes.fire() }
                    }
                }
            }
        }
    }

    suspend fun load() {
        runCatching { source.fetch() }.onSuccess { next ->
            seen?.let { announce(next.filter { n -> !n.read && n.id !in it }) }
            seen = seen.orEmpty() + next.map { it.id }
            _items.value = next
        }
    }

    private fun announce(arrived: List<AppNotification>) {
        if (arrived.isEmpty()) return
        val text = arrived.joinToString(" ") { AppNotification.notificationText(it) }
        // a live region only speaks when its text changes, and the same news can come twice
        _announcement.value = if (text == _announcement.value) "$text " else text
    }

    fun markAllRead() {
        val current = _items.value
        if (current.none { !it.read }) return
        _items.value = current.map { it.asRead }
        scope.launch { runCatching { source.markAllRead() } }
    }
}
