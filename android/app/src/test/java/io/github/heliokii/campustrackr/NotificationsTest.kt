package io.github.heliokii.campustrackr

import io.github.heliokii.campustrackr.data.AppNotification
import io.github.heliokii.campustrackr.data.Backend
import io.github.heliokii.campustrackr.data.NotificationKind
import io.github.heliokii.campustrackr.data.NotificationSource
import io.github.heliokii.campustrackr.data.NotificationsController
import io.github.heliokii.campustrackr.data.SupabaseNotificationSource
import io.github.heliokii.campustrackr.data.SupabaseRemoteChanges
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.RealtimeMessage
import io.github.jan.supabase.realtime.RealtimeProtocolVersion
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.realtime.websocket.RealtimeWebsocket
import io.github.jan.supabase.realtime.websocket.RealtimeWebsocketFactory
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.websocket.Frame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class NotificationsTest {
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** Rows per account; [signedIn] is whose rows the server would return. */
    private class FakeSource(val signedIn: MutableStateFlow<String?>) : NotificationSource {
        val rows = mutableMapOf<String, List<AppNotification>>()
        val live = mutableMapOf<String, MutableSharedFlow<Unit>>()

        override suspend fun fetch() = rows[signedIn.value].orEmpty()
        override fun inserts(userId: String): Flow<Unit> = live.getOrPut(userId) { MutableSharedFlow() }
        override suspend fun markAllRead() = Unit

        suspend fun claimArrives(userId: String, id: String) {
            rows[userId] = rows[userId].orEmpty() +
                AppNotification(id, NotificationKind.CLAIM_RECEIVED, "item-1", Instant.EPOCH)
            live[userId]?.emit(Unit)
        }

        fun listening(userId: String) = (live[userId]?.subscriptionCount?.value ?: 0) > 0
    }

    @Test
    fun liveNotificationsFollowTheSignedInAccount() = runBlocking {
        val session = MutableStateFlow<String?>(null)
        val source = FakeSource(session)
        val controller = NotificationsController(session, source)
        fun bell() = controller.items.value.map { it.id }

        // signed in after launch
        session.value = "finder"
        source.claimArrives("finder", "n-1")
        assertEquals(listOf("n-1"), bell())

        // signed out: nothing kept, nothing listened to
        session.value = null
        assertEquals(emptyList<String>(), bell())
        assertEquals(false, source.listening("finder"))

        // another account
        session.value = "owner"
        source.claimArrives("owner", "n-2")
        assertEquals(listOf("n-2"), bell())

        // switched without a signed-out step; the old account's claims no longer reach this bell
        session.value = "finder"
        assertEquals(false, source.listening("owner"))
        source.claimArrives("owner", "n-3")
        assertEquals(listOf("n-1"), bell())
        source.claimArrives("finder", "n-4")
        assertEquals(listOf("n-1", "n-4"), bell())
    }

    /** Realtime may ignore column grants, so a report row could carry its reporter to anyone listening. */
    @OptIn(SupabaseInternal::class)
    @Test
    fun reportsAreNeverListenedTo() = runBlocking {
        Backend.setDemoForTesting(false)
        val server = FakeRealtimeServer()
        val client = createSupabaseClient("https://sample.supabase.co", "sample-key") {
            httpEngine = OkHttp.create()
            install(Realtime) { websocketFactory = server }
        }
        val remote = SupabaseRemoteChanges { client }
        try {
            val guest = launch(Dispatchers.Default) { remote.changes(null).collect { } }
            val student = launch(Dispatchers.Default) { remote.changes("sample-student").collect { } }
            server.awaitJoins(client.realtime, 3)
            delay(200) // any further channel has joined by now
            assertEquals(setOf("claims", "conversations", "messages"), server.tables.toSet())
            guest.cancel()
            student.cancel()
        } finally {
            client.close()
            Backend.setDemoForTesting(null)
        }
    }

    /** Back closes the activity but not the process: the next one shares the client and its channels. */
    @OptIn(SupabaseInternal::class)
    @Test
    fun aReopenedAppStillGetsClaimsLive() = runBlocking {
        val server = FakeRealtimeServer()
        val client = createSupabaseClient("https://sample.supabase.co", "sample-key") {
            httpEngine = OkHttp.create()
            install(Realtime) { websocketFactory = server }
        }
        val closedActivity = launch(Dispatchers.Default) { SupabaseNotificationSource { client }.inserts("finder").collect { } }
        server.awaitJoins(client.realtime, 1)

        val reopened = Channel<Unit>(Channel.UNLIMITED)
        val job = launch(Dispatchers.Default) {
            runCatching { SupabaseNotificationSource { client }.inserts("finder").collect { reopened.send(Unit) } }
        }
        val received = withTimeoutOrNull(5_000) {
            while (reopened.tryReceive().isFailure) {
                server.pushInsert()
                delay(50)
            }
        }
        job.cancel()
        closedActivity.cancel()
        client.close()
        assertEquals("the reopened app never heard about the claim", Unit, received)
    }
}

/** Just enough of the Realtime protocol: confirm each join, then push inserts to every joined channel. */
@OptIn(SupabaseInternal::class, kotlin.ExperimentalSubclassOptIn::class)
private class FakeRealtimeServer : RealtimeWebsocketFactory, RealtimeWebsocket {
    private val frames = Channel<Frame>(Channel.UNLIMITED)
    private val joined = ConcurrentHashMap<String, String>() // topic -> join ref
    val tables: MutableSet<String> = ConcurrentHashMap.newKeySet() // every table a join asked for
    private var ref = 0

    override suspend fun create(url: String): RealtimeWebsocket = this
    override val hasIncomingMessages = true
    override fun makeRef() = (ref++).toString()
    override suspend fun receive(): Frame = frames.receive()
    override suspend fun send(data: ByteArray) = Unit
    override suspend fun blockUntilDisconnect() = Unit
    override fun disconnect() = Unit

    override suspend fun send(message: RealtimeMessage, vsn: RealtimeProtocolVersion) {
        if (message.event == "phx_leave") joined.remove(message.topic)
        if (message.event != "phx_join") return
        joined[message.topic] = message.joinRef!!
        val asked = message.payload["config"]!!.jsonObject["postgres_changes"]!!.jsonArray
        asked.forEach { tables += it.jsonObject["table"]!!.jsonPrimitive.content }
        reply(message.topic, "phx_reply", buildJsonObject {
            put("status", "ok")
            putJsonObject("response") {
                putJsonArray("postgres_changes") {
                    asked.forEach { add(JsonObject(it.jsonObject + ("id" to JsonPrimitive(1)))) }
                }
            }
        })
    }

    fun pushInsert() = joined.keys.forEach { topic ->
        reply(topic, "postgres_changes", buildJsonObject {
            putJsonArray("ids") { add(1) }
            putJsonObject("data") {
                put("type", "INSERT")
                putJsonObject("record") {}
                putJsonArray("columns") {}
                put("commit_timestamp", "2026-11-26T00:00:00Z")
            }
        })
    }

    suspend fun awaitJoins(realtime: Realtime, count: Int) = withTimeout(5_000) {
        while (realtime.subscriptions.values.count { it.status.value.name == "SUBSCRIBED" } < count) delay(20)
    }

    private fun reply(topic: String, event: String, payload: JsonObject) {
        val message = buildJsonArray {
            add(joined[topic]?.let(::JsonPrimitive) ?: JsonNull)
            add(JsonNull)
            add(topic)
            add(event)
            add(payload)
        }
        frames.trySend(Frame.Text(message.toString()))
    }
}
