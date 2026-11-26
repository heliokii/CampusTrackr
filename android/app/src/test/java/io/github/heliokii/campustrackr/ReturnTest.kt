package io.github.heliokii.campustrackr

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import io.github.heliokii.campustrackr.data.ChatSource
import io.github.heliokii.campustrackr.data.AppNotification
import io.github.heliokii.campustrackr.data.Backend
import io.github.heliokii.campustrackr.data.ClaimStatus
import io.github.heliokii.campustrackr.data.Conversation
import io.github.heliokii.campustrackr.data.ConversationRow
import io.github.heliokii.campustrackr.data.Dashboard
import io.github.heliokii.campustrackr.data.DemoItems
import io.github.heliokii.campustrackr.data.ItemStatus
import io.github.heliokii.campustrackr.data.ItemsRepository
import io.github.heliokii.campustrackr.data.NotificationClaimRef
import io.github.heliokii.campustrackr.data.NotificationKind
import io.github.heliokii.campustrackr.data.NotificationRow
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.theme.CampusTrackrTheme
import io.github.heliokii.campustrackr.theme.ThemeSetting
import io.github.heliokii.campustrackr.ui.screens.ThreadScreen
import io.github.heliokii.campustrackr.ui.signature.ReturnPath
import io.github.heliokii.campustrackr.ui.signature.returnSteps
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class ReturnTest {

    @get:Rule
    val rule = createComposeRule()

    private val confirmedAt = Instant.parse("2026-11-26T06:14:00Z")
    private val toasts = mutableListOf<String>()
    private var ticked = emptyList<String>()

    @Before
    fun setUp() {
        Backend.setDemoForTesting(true)
        Places.load(ApplicationProvider.getApplicationContext())
    }

    @After
    fun tearDown() {
        Backend.setDemoForTesting(null)
    }

    private fun chat(finder: Boolean, finderConfirmed: Boolean = false, ownerConfirmed: Boolean = false) = Conversation(
        claimId = "claim-1",
        finder = finder,
        createdAt = Instant.parse("2026-11-26T00:00:00Z"),
        item = DemoItems.items.first { !it.lost }.copy(status = ItemStatus.PENDING_CLAIM),
        finderConfirmedAt = confirmedAt.takeIf { finderConfirmed },
        ownerConfirmedAt = confirmedAt.takeIf { ownerConfirmed },
    )

    /** The chat against a stand-in server that follows confirm_return and withdraw_return. */
    private fun openThread(start: Conversation, theme: ThemeSetting = ThemeSetting.LIGHT, fontScale: Float = 1f) {
        var server = start
        fun set(mine: Boolean) {
            val at = confirmedAt.takeIf { mine }
            server = if (server.finder) server.copy(finderConfirmedAt = at) else server.copy(ownerConfirmedAt = at)
        }
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                CampusTrackrTheme(themeSetting = theme) {
                    ThreadScreen(
                        id = "claim-1",
                        canPop = true,
                        onPop = {},
                        onBackToChats = {},
                        onHome = {},
                        onOpenItem = {},
                        onToast = { toasts += it },
                        claims = FakeClaims().apply {
                            val lost = start.item!!.copy(id = "sample-lost", lost = true, name = "Sample item: lost tumbler", status = ItemStatus.ACTIVE)
                            dashboard = Dashboard(received = emptyList(), mine = emptyList(), reports = listOf(lost))
                        },
                        source = object : ChatSource by FakeChat() {
                            override suspend fun loadThread(claimId: String) = server
                            override suspend fun confirmReturn(claimId: String, lostIds: List<String>): Boolean {
                                ticked = lostIds
                                set(true)
                                val closed = server.finderConfirmed && server.ownerConfirmed
                                if (closed) server = server.copy(item = server.item!!.copy(status = ItemStatus.RESOLVED))
                                return closed
                            }
                            override suspend fun withdrawReturn(claimId: String) = set(false)
                        },
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    private fun confirmThroughSheet() {
        rule.onNodeWithText("Mark as returned").performClick()
        rule.waitForIdle()
        // the sheet's button is the second "Mark as returned" that can be tapped
        rule.onAllNodes(hasText("Mark as returned") and hasClickAction()).onLast().performClick()
        rule.waitForIdle()
    }

    private fun confirmThenUndo(finder: Boolean, other: String, theme: ThemeSetting) {
        openThread(chat(finder), theme, fontScale = 2f)
        confirmThroughSheet()

        val waiting = "Waiting for the ${other.lowercase()} to confirm"
        rule.onNodeWithText(waiting).assertExists()
        rule.onNodeWithContentDescription("Step 03 / 04 · $other to confirm").assertExists()
        rule.onAllNodesWithText("Mark as returned").assertCountEquals(0)
        assertEquals(listOf("Confirmed. $waiting."), toasts)

        rule.onNodeWithText("Undo").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Mark as returned").assertExists()
        rule.onNodeWithText(waiting).assertDoesNotExist()
        rule.onNodeWithContentDescription("Step 03 / 04 · Approved").assertExists()
    }

    @Test
    fun finderConfirmsThenUndoes() = confirmThenUndo(finder = true, other = "Owner", ThemeSetting.LIGHT)

    @Test
    fun ownerConfirmsThenUndoes() = confirmThenUndo(finder = false, other = "Finder", ThemeSetting.DARK)

    @Test
    fun secondConfirmationClosesTheReport() {
        openThread(chat(finder = false, finderConfirmed = true))
        rule.onNodeWithContentDescription("Step 03 / 04 · You to confirm").assertExists()
        rule.onNodeWithText("The finder marked this returned · Nov 26, 2:14 PM").assertExists()

        confirmThroughSheet()
        rule.onNodeWithText("You marked this returned · Nov 26, 2:14 PM").assertExists()

        rule.onNodeWithContentDescription("Step 04 / 04 · Returned").assertExists()
        rule.onAllNodesWithText("Mark as returned").assertCountEquals(0)
        rule.onNodeWithText("Undo").assertDoesNotExist()
        assertEquals(listOf("Returned. This report is now closed."), toasts)
    }

    @Test
    fun theOwnersChatSheetCanCloseTheirLostReport() {
        openThread(chat(finder = false))
        rule.onNodeWithText("Mark as returned").performClick()
        rule.onNodeWithText("Sample item: lost tumbler", substring = true).assertIsOff().performClick()
        rule.onAllNodes(hasText("Mark as returned") and hasClickAction()).onLast().performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(listOf("sample-lost"), ticked)
    }

    @Test
    fun returnPathNamesWhoStillHasToConfirm() {
        rule.setContent { CampusTrackrTheme { ReturnPath(step = 3, waitingOn = "owner") } }
        rule.onNodeWithContentDescription("Approved, current step").assertDoesNotExist()
        rule.onNodeWithContentDescription("Owner to confirm, current step").assertExists()
        rule.onNodeWithContentDescription("Returned, not yet").assertExists()
    }

    @Test
    fun theWaitingStepSitsBetweenApprovedAndReturned() {
        val item = chat(finder = true).item!!
        assertEquals(3, ItemsRepository.returnStep(ItemStatus.PENDING_CLAIM, ClaimStatus.APPROVED, waitingOn = "owner"))
        assertEquals(
            "Waiting for the owner to confirm",
            ItemsRepository.statusText(item, ClaimStatus.APPROVED, waitingOn = "owner"),
        )

        val row = ConversationRow(claimId = "c-1", finderId = "me", createdAt = "2026-11-26T00:00:00Z")
        fun waitingOn(finderAt: String?, ownerAt: String?) =
            Conversation.fromRow(row.copy(finderConfirmedAt = finderAt, ownerConfirmedAt = ownerAt), me = "me").waitingOn
        val at = "2026-11-26T01:00:00Z"
        assertNull(waitingOn(null, null))
        assertEquals("owner", waitingOn(at, null))
        assertEquals("you", waitingOn(null, at))
        assertNull(waitingOn(at, at))
        // the desk can close a report that only one side confirmed
        assertNull(chat(finder = true, finderConfirmed = true).let {
            it.copy(item = it.item!!.copy(status = ItemStatus.RESOLVED))
        }.waitingOn)
    }

    @Test
    fun nobodyIsToldToWaitForThemselves() {
        fun text(viewerIsFinder: Boolean, finderConfirmed: Boolean) = ItemsRepository.waitingText(
            ItemsRepository.waitingOn(
                ItemStatus.PENDING_CLAIM,
                finderConfirmed = finderConfirmed,
                ownerConfirmed = !finderConfirmed,
                viewerIsFinder = viewerIsFinder,
            )!!,
        )
        assertEquals("Waiting for the owner to confirm", text(viewerIsFinder = true, finderConfirmed = true))
        assertEquals("Waiting for you to confirm", text(viewerIsFinder = true, finderConfirmed = false))
        assertEquals("Waiting for you to confirm", text(viewerIsFinder = false, finderConfirmed = true))
        assertEquals("Waiting for the finder to confirm", text(viewerIsFinder = false, finderConfirmed = false))
        assertEquals("You to confirm", returnSteps("you")[2])
    }

    @Test
    fun returnNotificationsHaveTheirOwnWords() {
        fun of(kind: String) = AppNotification.fromRow(
            NotificationRow(id = "n", kind = kind, itemId = "i", createdAt = "2026-11-26T00:00:00Z"),
        )
        assertEquals(NotificationKind.RETURN_CONFIRMED, of("return_confirmed").kind)
        assertEquals(NotificationKind.RETURNED, of("returned").kind)
        // the recipient is user_id: whoever isn't the claimant is the finder
        fun confirmedTo(userId: String) = AppNotification.notificationText(
            AppNotification.fromRow(
                NotificationRow(
                    id = "n",
                    kind = "return_confirmed",
                    itemId = "i",
                    createdAt = "2026-11-26T00:00:00Z",
                    userId = userId,
                    claims = NotificationClaimRef(claimantId = "owner-id"),
                ),
            ),
        )
        assertEquals("The finder confirmed the return of a report. Confirm it too.", confirmedTo("owner-id"))
        assertEquals("The owner confirmed the return of a report. Confirm it too.", confirmedTo("finder-id"))
        assertEquals("Both sides confirmed the return of a report.", AppNotification.notificationText(of("returned")))
    }
}
