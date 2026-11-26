package io.github.heliokii.campustrackr.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.postgresChangeFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import java.time.Instant

@Serializable
data class MessageRow(
    val id: String,
    val body: String,
    @SerialName("sender_id") val senderId: String,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class ConversationRow(
    @SerialName("claim_id") val claimId: String,
    @SerialName("finder_id") val finderId: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("finder_confirmed_at") val finderConfirmedAt: String? = null,
    @SerialName("owner_confirmed_at") val ownerConfirmedAt: String? = null,
    @SerialName("finder_hidden_at") val finderHiddenAt: String? = null,
    @SerialName("owner_hidden_at") val ownerHiddenAt: String? = null,
    val items: ItemRow? = null,
    val messages: List<MessageRow> = emptyList(),
)

data class ChatMessage(
    val id: String,
    val body: String,
    val mine: Boolean,
    val createdAt: Instant,
) {
    companion object {
        fun fromRow(r: MessageRow, me: String): ChatMessage = ChatMessage(
            id = r.id,
            body = r.body,
            mine = r.senderId == me,
            createdAt = Format.parseInstant(r.createdAt),
        )
    }
}

data class Conversation(
    val claimId: String,
    val finder: Boolean,
    val createdAt: Instant,
    val item: Item? = null,
    val messages: List<ChatMessage> = emptyList(),
    val finderConfirmedAt: Instant? = null,
    val ownerConfirmedAt: Instant? = null,
    /** When this student swiped the chat off their list; the other side's time is theirs alone. */
    val hiddenAt: Instant? = null,
) {
    val finderConfirmed: Boolean get() = finderConfirmedAt != null
    val ownerConfirmed: Boolean get() = ownerConfirmedAt != null
    /** A message after [hiddenAt] brings the chat back. */
    val hidden: Boolean get() = hiddenAt != null && last?.createdAt?.isAfter(hiddenAt) != true
    val iConfirmed: Boolean get() = if (finder) finderConfirmed else ownerConfirmed
    val waitingOn: String?
        get() = ItemsRepository.waitingOn(item?.status ?: ItemStatus.PENDING_CLAIM, finderConfirmed, ownerConfirmed, finder)

    /** The thread's line for each side that has confirmed. Taking a confirmation back removes its line. */
    val returnMarks: List<ReturnMark>
        get() = listOfNotNull(
            finderConfirmedAt?.let { ReturnMark.of(it, mine = finder, other) },
            ownerConfirmedAt?.let { ReturnMark.of(it, mine = !finder, other) },
        )
    val last: ChatMessage? get() = messages.firstOrNull()
    val lastActive: Instant get() = last?.createdAt ?: createdAt
    val other: String get() = if (finder) "The owner" else "The finder"

    companion object {
        fun fromRow(r: ConversationRow, me: String): Conversation = Conversation(
            claimId = r.claimId,
            finder = r.finderId == me,
            createdAt = Format.parseInstant(r.createdAt),
            item = r.items?.let { Item.fromRow(it) },
            messages = r.messages.map { ChatMessage.fromRow(it, me) }.sortedByDescending { it.createdAt },
            finderConfirmedAt = r.finderConfirmedAt?.let(Format::parseInstant),
            ownerConfirmedAt = r.ownerConfirmedAt?.let(Format::parseInstant),
            hiddenAt = (if (r.finderId == me) r.finderHiddenAt else r.ownerHiddenAt)?.let { Format.parseInstant(it) },
        )
    }
}

data class ReturnMark(val mine: Boolean, val at: Instant, val text: String) {
    companion object {
        fun of(at: Instant, mine: Boolean, other: String) =
            ReturnMark(mine, at, "${if (mine) "You" else other} marked this returned · ${Format.formatWhen(at)}")
    }
}

private const val CONVERSATION_COLUMNS = "claim_id, finder_id, created_at, finder_confirmed_at, owner_confirmed_at, finder_hidden_at, owner_hidden_at, items($ITEM_COLUMNS), messages(id, body, sender_id, created_at)"
private const val MESSAGE_COLUMNS = "id, body, sender_id, created_at"

/** The chat calls the screens make; tests swap in a fake through the app container. */
interface ChatSource {
    suspend fun loadConversations(): List<Conversation>
    suspend fun loadThread(claimId: String): Conversation?
    suspend fun sendMessage(claimId: String, body: String): ChatMessage
    fun listenToThread(claimId: String, onMessage: (ChatMessage) -> Unit): () -> Unit
    suspend fun confirmReturn(claimId: String, lostIds: List<String> = emptyList()): Boolean
    suspend fun withdrawReturn(claimId: String)
    suspend fun hideChat(claimId: String)
    suspend fun unhideChat(claimId: String)
}

object ChatRepository : ChatSource {
    val meetingPoints = listOf("Library guard desk", "CICS lobby", "Student Service Center")

    fun meetingText(place: String): String = "Can we meet at the $place?"

    fun validateMessage(body: String): String? {
        val text = body.trim()
        if (text.isEmpty()) return "Write a message first."
        if (text.length > 2000) return "Keep it under 2,000 characters."
        return null
    }

    fun mergeMessage(thread: List<ChatMessage>, m: ChatMessage): List<ChatMessage> =
        if (thread.any { it.id == m.id }) thread else (listOf(m) + thread).sortedByDescending { it.createdAt }

    override suspend fun loadConversations(): List<Conversation> {
        val me = Backend.client.auth.currentUserOrNull()!!.id
        val rows = Backend.client.postgrest.from("conversations").select(Columns.raw(CONVERSATION_COLUMNS)) {
            order("created_at", Order.DESCENDING, referencedTable = "messages")
            limit(1, referencedTable = "messages")
        }.decodeList<ConversationRow>()
        return rows.map { Conversation.fromRow(it, me) }.sortedByDescending { it.lastActive }
    }

    override suspend fun loadThread(claimId: String): Conversation? {
        val me = Backend.client.auth.currentUserOrNull()!!.id
        return try {
            val row = Backend.client.postgrest.from("conversations").select(Columns.raw(CONVERSATION_COLUMNS)) {
                filter { eq("claim_id", claimId) }
                order("created_at", Order.DESCENDING, referencedTable = "messages")
                limit(200, referencedTable = "messages")
            }.decodeSingleOrNull<ConversationRow>()
            row?.let { Conversation.fromRow(it, me) }
        } catch (e: PostgrestRestException) {
            if (e.code == "22P02") return null
            throw e
        }
    }

    override suspend fun sendMessage(claimId: String, body: String): ChatMessage {
        val me = Backend.client.auth.currentUserOrNull()!!.id
        val row = Backend.client.postgrest.from("messages").insert(
            buildJsonObject {
                put("conversation_id", claimId)
                put("body", body.trim())
            }
        ) {
            select(Columns.raw(MESSAGE_COLUMNS))
        }.decodeSingle<MessageRow>()
        return ChatMessage.fromRow(row, me)
    }

    override fun listenToThread(claimId: String, onMessage: (ChatMessage) -> Unit): () -> Unit {
        val me = Backend.client.auth.currentUserOrNull()!!.id
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val channel = Backend.client.channel("messages:$claimId")
        val job = scope.launch {
            runCatching {
                val flow = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
                    table = "messages"
                    filter("conversation_id", FilterOperator.EQ, claimId)
                }
                channel.subscribe()
                flow.collect { action ->
                    val row = action.decodeRecord<MessageRow>()
                    onMessage(ChatMessage.fromRow(row, me))
                }
            }
        }
        return {
            job.cancel()
            CoroutineScope(Dispatchers.IO).launch { runCatching { channel.unsubscribe() } }
        }
    }

    /**
     * Confirms this student's side of the return. True when both have, which closes the report.
     * [lostIds] are the student's own lost reports to close along with it.
     */
    override suspend fun confirmReturn(claimId: String, lostIds: List<String>): Boolean =
        Backend.client.postgrest.rpc(
            "confirm_return",
            buildJsonObject {
                put("claim_id", claimId)
                if (lostIds.isNotEmpty()) putJsonArray("lost_item_ids") { lostIds.forEach { add(it) } }
            },
        ).decodeAs<Boolean>()

    override suspend fun withdrawReturn(claimId: String) {
        Backend.client.postgrest.rpc("withdraw_return", buildJsonObject { put("claim_id", claimId) })
    }

    override suspend fun hideChat(claimId: String) {
        Backend.client.postgrest.rpc("hide_chat", buildJsonObject { put("claim_id", claimId) })
    }

    override suspend fun unhideChat(claimId: String) {
        Backend.client.postgrest.rpc("unhide_chat", buildJsonObject { put("claim_id", claimId) })
    }
}
