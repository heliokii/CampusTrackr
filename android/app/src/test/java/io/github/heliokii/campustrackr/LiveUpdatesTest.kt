package io.github.heliokii.campustrackr

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.heliokii.campustrackr.data.AppNotification
import io.github.heliokii.campustrackr.data.Claim
import io.github.heliokii.campustrackr.data.ClaimStatus
import io.github.heliokii.campustrackr.data.Conversation
import io.github.heliokii.campustrackr.data.Dashboard
import io.github.heliokii.campustrackr.data.DemoItems
import io.github.heliokii.campustrackr.data.Item
import io.github.heliokii.campustrackr.data.ItemStatus
import io.github.heliokii.campustrackr.data.NotificationKind
import io.github.heliokii.campustrackr.data.Viewer
import io.github.heliokii.campustrackr.navigation.AppRoute
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

/** Screens catch up on their own: after the change signal, on coming back into view, and on Browse's poll. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class LiveUpdatesTest {

    @get:Rule
    val app = AppHarness()

    private val held = DemoItems.items.first().copy(status = ItemStatus.PENDING_CLAIM)
    private val pending = Claim(
        id = "sample-claim",
        itemId = held.id,
        proof = "Sample proof",
        status = ClaimStatus.PENDING,
        createdAt = Instant.now(),
        item = held,
    )
    private val approved = pending.copy(status = ClaimStatus.APPROVED)
    private val waitingText = "Waiting for the finder to check your proof."
    private val approvedText = "Approved. A private chat is open to plan the handover."

    private fun claimant(claim: Claim) {
        app.claims.dashboard = Dashboard(received = emptyList(), mine = listOf(claim), reports = emptyList())
        app.claims.viewers[claim.itemId] = Viewer(mine = false, claim = claim)
    }

    private fun conversation(item: Item) = Conversation(pending.id, finder = false, createdAt = Instant.now(), item = item)

    private fun notice() =
        AppNotification("sample-n", NotificationKind.CLAIM_APPROVED, held.id, Instant.now(), held.name)

    /** Every kept-alive tab has its own header bell. */
    private fun assertBellShowsOne() {
        app.ui.onAllNodesWithContentDescription("Notifications, 1 new").onFirst().assertExists()
    }

    private fun shows(text: String) = app.ui.onNodeWithText(text).performScrollTo().assertIsDisplayed()

    @Test
    fun theSignalUpdatesTheBellAndTheClaimCard() {
        claimant(pending)
        app.launch()
        app.ui.onNodeWithContentDescription("Activity").performClick()
        app.ui.onNodeWithText("My claims").performScrollTo().performClick()
        shows(waitingText)

        claimant(approved)
        app.notifications.add(notice())
        app.fire()

        shows(approvedText)
        assertBellShowsOne()
    }

    @Test
    fun theSignalUpdatesTheItemStatus() {
        app.items = listOf(held)
        claimant(pending)
        app.launch(start = AppRoute.ItemDetail(held.id))
        app.ui.onNodeWithText("Claim pending").assertExists()

        claimant(approved)
        app.fire()

        app.ui.onNodeWithText("Claim approved").assertExists()
    }

    @Test
    fun theSignalUpdatesTheChatHeader() {
        app.chat.conversations = listOf(conversation(held))
        app.launch(start = AppRoute.ChatThread(pending.id))
        app.ui.onNodeWithContentDescription("Step 03 / 04 · Approved").assertExists()

        app.chat.conversations = listOf(conversation(held.copy(status = ItemStatus.RESOLVED)))
        app.fire()

        app.ui.onNodeWithContentDescription("Step 04 / 04 · Returned").assertExists()
    }

    @Test
    fun aReturnMovesTheChatOutOfHandoversToPlan() {
        app.chat.conversations = listOf(conversation(held))
        app.launch()
        app.ui.onNodeWithContentDescription("Chat").performClick()
        app.ui.onNodeWithContentDescription("Handovers to plan", substring = true).assertExists()

        app.chat.conversations = listOf(conversation(held.copy(status = ItemStatus.RESOLVED)))
        app.fire()

        app.ui.onNodeWithContentDescription("Handovers to plan", substring = true).assertDoesNotExist()
        app.ui.onNodeWithContentDescription("Chat about ${held.name}. Returned.", substring = true).assertExists()
    }

    @Test
    fun browseShowsNewReportsAndDropsReturnedOnesWithoutAPull() {
        val returned = DemoItems.items[0]
        val fresh = returned.copy(id = "sample-fresh", name = "Sample item, purple kite")
        app.items = listOf(returned)
        app.launch()
        app.ui.onNodeWithContentDescription(returned.name, substring = true).assertExists()

        app.items = listOf(fresh)
        app.fire()

        app.ui.onNodeWithContentDescription(fresh.name, substring = true).assertExists()
        app.ui.onNodeWithContentDescription(returned.name, substring = true).assertDoesNotExist()
    }

    @Test
    fun browsePollsWhenNothingSignals() {
        val fresh = DemoItems.items[0].copy(id = "sample-fresh", name = "Sample item, purple kite")
        app.items = emptyList()
        app.launch()

        app.items = listOf(fresh)
        app.ui.mainClock.advanceTimeBy(31_000)
        app.ui.waitForIdle()

        app.ui.onNodeWithContentDescription(fresh.name, substring = true).assertExists()
    }

    @Test
    fun comingBackToATabReloadsIt() {
        claimant(pending)
        app.launch()
        app.ui.onNodeWithContentDescription("Activity").performClick()
        app.ui.onNodeWithText("My claims").performScrollTo().performClick()
        shows(waitingText)
        app.ui.onNodeWithContentDescription("Browse").performClick()

        // changed with no signal at all
        claimant(approved)
        app.notifications.add(notice())
        app.ui.onNodeWithContentDescription("Activity").performClick()

        shows(approvedText)
        assertBellShowsOne()
    }

    @Test
    fun deletingTheAccountFiresTheSignal() {
        app.launch()
        val before = app.container.changes.version.value

        runBlocking { app.container.account.deleteAccount() }

        assertEquals(before + 1, app.container.changes.version.value)
    }

    @Test
    fun theStudentsOwnDecisionFiresTheSignal() {
        app.claims.dashboard = Dashboard(received = listOf(pending), mine = emptyList(), reports = emptyList())
        app.claims.onDecide = { app.notifications.add(notice()) }
        app.launch()
        app.ui.onNodeWithContentDescription("Activity").performClick()

        app.ui.onNodeWithText("Approve claim").performScrollTo().performClick()
        app.ui.onAllNodesWithText("Approve claim").onLast().performClick() // the confirm sheet's button
        app.ui.waitForIdle()

        // nothing but the signal tells the bell to look again
        assertBellShowsOne()
    }
}
