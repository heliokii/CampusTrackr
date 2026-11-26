package io.github.heliokii.campustrackr.data

import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant

enum class NotificationKind { CLAIM_RECEIVED, CLAIM_APPROVED, CLAIM_REJECTED }

@Serializable
data class NotificationItemRef(@SerialName("item_name") val itemName: String? = null)

@Serializable
data class NotificationRow(
    val id: String,
    val kind: String,
    @SerialName("item_id") val itemId: String,
    @SerialName("read_at") val readAt: String? = null,
    @SerialName("created_at") val createdAt: String,
    val items: NotificationItemRef? = null,
)

data class AppNotification(
    val id: String,
    val kind: NotificationKind,
    val itemId: String,
    val createdAt: Instant,
    val itemName: String? = null,
    val read: Boolean = false,
) {
    val asRead: AppNotification get() = copy(read = true)

    companion object {
        fun fromRow(r: NotificationRow): AppNotification = AppNotification(
            id = r.id,
            kind = when (r.kind) {
                "claim_approved" -> NotificationKind.CLAIM_APPROVED
                "claim_rejected" -> NotificationKind.CLAIM_REJECTED
                else -> NotificationKind.CLAIM_RECEIVED
            },
            itemId = r.itemId,
            itemName = r.items?.itemName,
            read = r.readAt != null,
            createdAt = Format.parseInstant(r.createdAt),
        )

        fun notificationText(n: AppNotification): String {
            val name = n.itemName ?: "a report"
            return when (n.kind) {
                NotificationKind.CLAIM_RECEIVED -> "Someone claimed $name. Check their proof."
                NotificationKind.CLAIM_APPROVED -> "Your claim on $name was approved."
                NotificationKind.CLAIM_REJECTED -> "Your claim on $name wasn't approved."
            }
        }
    }
}

/** Where notifications come from; tests swap in a fake through the app container. */
interface NotificationsSource {
    suspend fun load(): List<AppNotification>

    /** Emits when a new notification for [userId] arrives. */
    fun changes(userId: String): Flow<Unit>
    suspend fun markAllRead()
}

object SupabaseNotifications : NotificationsSource {
    override suspend fun load(): List<AppNotification> =
        Backend.client.postgrest.from("notifications")
            .select(Columns.raw("id, kind, item_id, read_at, created_at, items(item_name)")) {
                order("created_at", Order.DESCENDING)
                limit(50)
            }.decodeList<NotificationRow>()
            .map { AppNotification.fromRow(it) }

    override fun changes(userId: String): Flow<Unit> = flow {
        val ch = Backend.client.channel("notifications:$userId")
        try {
            val inserts = ch.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
                table = "notifications"
                filter("user_id", FilterOperator.EQ, userId)
            }
            ch.subscribe()
            inserts.collect { emit(Unit) }
        } finally {
            withContext(NonCancellable) { runCatching { ch.unsubscribe() } }
        }
    }

    override suspend fun markAllRead() {
        Backend.client.postgrest.from("notifications").update(
            buildJsonObject { put("read_at", Instant.now().toString()) }
        ) {
            filter { exact("read_at", null) }
        }
    }
}

class NotificationsController(
    private val auth: AuthController,
    private val source: NotificationsSource = SupabaseNotifications,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _items = MutableStateFlow<List<AppNotification>>(emptyList())
    val items: StateFlow<List<AppNotification>> = _items.asStateFlow()

    private var currentUser: String? = null
    private var listenJob: Job? = null

    init {
        scope.launch {
            // A demo build never has a user id, so the source is only reached with a real or fake session.
            auth.userId.collect { uid ->
                if (uid == currentUser) return@collect
                currentUser = uid
                listenJob?.cancel()
                listenJob = null
                _items.value = emptyList()
                if (uid != null) {
                    load()
                    listenJob = scope.launch {
                        runCatching { source.changes(uid).collect { load() } }
                    }
                }
            }
        }
    }

    suspend fun load() {
        runCatching { source.load() }.onSuccess { _items.value = it }
    }

    fun markAllRead() {
        val current = _items.value
        if (current.none { !it.read }) return
        _items.value = current.map { it.asRead }
        scope.launch {
            runCatching { source.markAllRead() }
        }
    }
}
