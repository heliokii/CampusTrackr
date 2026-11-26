package io.github.heliokii.campustrackr

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import io.github.heliokii.campustrackr.data.Account
import io.github.heliokii.campustrackr.data.AccountSource
import io.github.heliokii.campustrackr.data.AppNotification
import io.github.heliokii.campustrackr.data.AuthController
import io.github.heliokii.campustrackr.data.Backend
import io.github.heliokii.campustrackr.data.ChatMessage
import io.github.heliokii.campustrackr.data.ChatSource
import io.github.heliokii.campustrackr.data.ClaimsSource
import io.github.heliokii.campustrackr.data.Conversation
import io.github.heliokii.campustrackr.data.Dashboard
import io.github.heliokii.campustrackr.data.DemoItems
import io.github.heliokii.campustrackr.data.NotificationSource
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.data.SendReportResult
import io.github.heliokii.campustrackr.data.SubmitClaimResult
import io.github.heliokii.campustrackr.data.Viewer
import io.github.heliokii.campustrackr.navigation.AppRoute
import io.github.heliokii.campustrackr.theme.ThemeSetting
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.runBlocking
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import java.time.Instant

/**
 * The whole app (tab shell, routes, overlays) on demo data, signed in as a made-up student, offline from any backend.
 *
 * ```
 * @RunWith(RobolectricTestRunner::class)
 * @Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
 * class MyTest {
 *     @get:Rule val app = AppHarness()
 *
 *     @Test fun example() {
 *         app.claims.dashboard = ...   // set what the student has, before launch
 *         app.launch()
 *         app.ui.onNodeWithContentDescription("Activity").performClick()
 *         app.back()
 *     }
 * }
 * ```
 *
 * - [claims], [chat], [notifications], [items]: what the app reads. Change their fields at any time; screens see it
 *   on their next load. [fire] (the app's change signal) or [FakeNotifications.push] is how "something happened"
 *   reaches a running app. Writes (claim, decide, send, mark returned) succeed and change nothing
 *   (for returns, set `chat.onConfirm` and `chat.onWithdraw` to follow them).
 * - Filing a report succeeds and "creates" [filedItemId], a sample item, so its screen can open.
 * - [account]: the made-up student's profile. Deleting it succeeds unless `onDelete` throws.
 * - Desk calls have no backend here and fail as if offline.
 * - [launch]: 360dp (from the class's `@Config`), 2.0 font scale, light unless told otherwise.
 *   `guest = true` starts signed out; [signIn] then stands for finishing the sign-in screen.
 * - [container]: the launched app's container, for what outlives the screen (settings).
 * - [ui]: the Compose test rule. Assert on what the student sees; stamps expose their sentence-case text as the
 *   content description.
 * - [back]: the system Back button.
 * - The Map tab composes without the native map (`LocalInspectionMode`).
 */
class AppHarness : TestRule {
    val ui = createAndroidComposeRule<ComponentActivity>()
    val claims = FakeClaims()
    val chat = FakeChat()
    val notifications = FakeNotifications()
    var items = DemoItems.items
    lateinit var container: AppContainer
        private set

    val account = FakeAccount()
    var filedItemId = "sample-01"
    /** Runs while a report is being sent; suspend in it to keep the send in flight. */
    var whileSending: suspend () -> Unit = {}
    /** Fires the app's change signal, as a write or the other side would. */
    fun fire() {
        ui.runOnUiThread { container.changes.fire() }
        ui.waitForIdle()
    }

    override fun apply(base: Statement, description: Description): Statement {
        val inner = ui.apply(base, description)
        return object : Statement() {
            override fun evaluate() {
                Backend.setDemoForTesting(true)
                try {
                    inner.evaluate()
                } finally {
                    Backend.setDemoForTesting(null)
                }
            }
        }
    }

    fun launch(theme: ThemeSetting = ThemeSetting.LIGHT, start: AppRoute = AppRoute.Browse(), guest: Boolean = false) {
        Places.load(ApplicationProvider.getApplicationContext())
        container = AppContainer(
            context = ApplicationProvider.getApplicationContext(),
            auth = AuthController(demoUserId = if (guest) null else "sample-student"),
            claims = claims,
            chat = chat,
            notificationSource = notifications,
            demoItems = { items },
            reportRemote = { _, _ ->
                whileSending()
                SendReportResult(filedItemId, failedPhotos = 0)
            },
            accountSource = account,
        )
        runBlocking { container.settings.setThemeMode(theme) }
        ui.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(base.density, fontScale = 2.0f),
                LocalInspectionMode provides true,
            ) {
                CampusTrackrApp(container = container, initialRoute = start)
            }
        }
        ui.waitForIdle()
    }

    fun signIn() {
        ui.runOnUiThread { container.auth.demoSignIn("sample-student") }
        ui.waitForIdle()
    }

    fun back() {
        ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }
        ui.waitForIdle()
    }
}

class FakeClaims : ClaimsSource {
    var dashboard = Dashboard(received = emptyList(), mine = emptyList(), reports = emptyList())

    /** By item id. An item that isn't listed is someone else's, unclaimed by this student. */
    val viewers = mutableMapOf<String, Viewer>()

    override suspend fun submitClaim(itemId: String, proof: String, photo: ByteArray?) =
        SubmitClaimResult(id = "sample-claim", photoFailed = false)

    override suspend fun viewerOf(itemId: String) = viewers[itemId] ?: Viewer(mine = false, claim = null)
    override suspend fun loadDashboard() = dashboard
    override suspend fun myReports() = dashboard.reports
    var onDecide: () -> Unit = {}

    override suspend fun decideClaim(id: String, approve: Boolean, reason: String) = onDecide()
}

class FakeChat : ChatSource {
    var conversations = emptyList<Conversation>()

    override suspend fun loadConversations() = conversations
    override suspend fun loadThread(claimId: String) = conversations.firstOrNull { it.claimId == claimId }
    override suspend fun sendMessage(claimId: String, body: String) =
        ChatMessage(id = "sample-message-${body.hashCode()}", body = body, mine = true, createdAt = Instant.now())

    override fun listenToThread(claimId: String, onMessage: (ChatMessage) -> Unit): () -> Unit = {}
    /** Stand-ins for confirm_return and withdraw_return; set them to follow the confirmations. */
    var onConfirm: (lostIds: List<String>) -> Boolean = { false }
    var onWithdraw: () -> Unit = {}

    override suspend fun confirmReturn(claimId: String, lostIds: List<String>) = onConfirm(lostIds)
    override suspend fun withdrawReturn(claimId: String) = onWithdraw()

    /** Hiding works like the database: this student's side of [conversations] changes. Throw from [onHide] to fail. */
    var onHide: () -> Unit = {}

    override suspend fun hideChat(claimId: String) {
        onHide()
        setHidden(claimId, Instant.now())
    }

    override suspend fun unhideChat(claimId: String) = setHidden(claimId, null)

    private fun setHidden(claimId: String, at: Instant?) {
        conversations = conversations.map { if (it.claimId == claimId) it.copy(hiddenAt = at) else it }
    }
}

class FakeAccount : AccountSource {
    var profile = Account(name = "Sample student", email = "sample@example.com")
    var onDelete: () -> Unit = {}

    override suspend fun loadAccount() = profile
    override suspend fun uploadAvatar(webp: ByteArray) = "sample-avatar"
    override suspend fun avatarUrl(path: String) = path
    override suspend fun deleteAccount() = onDelete()
}

class FakeNotifications : NotificationSource {
    private var inbox = emptyList<AppNotification>()
    private val signal = MutableSharedFlow<Unit>(extraBufferCapacity = 16)

    /** Adds a notification the running app hasn't been told about. */
    fun add(notification: AppNotification) {
        inbox = listOf(notification) + inbox
    }

    /** Adds a notification and tells the running app, like a Realtime insert. */
    fun push(notification: AppNotification) {
        add(notification)
        signal.tryEmit(Unit)
    }

    override suspend fun fetch() = inbox
    override fun inserts(userId: String): Flow<Unit> = signal
    override suspend fun markAllRead() {
        inbox = inbox.map { it.asRead }
    }
}
