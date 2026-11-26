package io.github.heliokii.campustrackr

import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.heliokii.campustrackr.data.Claim
import io.github.heliokii.campustrackr.data.ClaimStatus
import io.github.heliokii.campustrackr.data.Dashboard
import io.github.heliokii.campustrackr.data.DemoItems
import io.github.heliokii.campustrackr.data.Handover
import io.github.heliokii.campustrackr.data.ItemStatus
import io.github.heliokii.campustrackr.theme.ThemeSetting
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

/** The cards on Claims and reports say the same status as the item screen, at 360dp and 2.0 font scale. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class CardStatusTest {

    @get:Rule
    val app = AppHarness()

    private val tumbler = DemoItems.items.first { it.name == "Vacuum tumbler, black" }
    private val approved = Handover()
    private val ownerWaits = Handover(ownerConfirmed = true)
    private val both = Handover(finderConfirmed = true, ownerConfirmed = true)

    private fun claim(
        handover: Handover?,
        status: ClaimStatus = ClaimStatus.APPROVED,
        itemStatus: ItemStatus = ItemStatus.PENDING_CLAIM,
    ) = Claim(
        id = "sample-claim",
        itemId = tumbler.id,
        proof = "Sample proof",
        status = status,
        createdAt = Instant.now(),
        item = tumbler.copy(status = itemStatus),
        handover = handover,
    )

    private fun returned() = claim(both, itemStatus = ItemStatus.RESOLVED)

    private fun open(subTab: String, dashboard: Dashboard, theme: ThemeSetting = ThemeSetting.LIGHT) {
        app.items = emptyList() // Browse stays alive behind, and its cards would answer the same queries
        app.claims.dashboard = dashboard
        app.launch(theme)
        app.ui.onNodeWithContentDescription("Activity").performClick()
        app.ui.onNodeWithText(subTab).performScrollTo().performClick()
        app.ui.waitForIdle()
    }

    private fun mine(claim: Claim) = Dashboard(received = emptyList(), mine = listOf(claim), reports = emptyList())

    private fun chip(word: String) = app.ui.onNodeWithContentDescription(word).performScrollTo().assertIsDisplayed()

    private fun neverSays(vararg words: String) = words.forEach {
        app.ui.onAllNodes(hasContentDescription(it, substring = true)).assertCountEquals(0)
    }

    @Test
    fun myApprovedClaimSaysClaimApprovedOnly() {
        open("My claims", mine(claim(approved)))
        chip("Claim approved")
        neverSays("Claim pending")
    }

    @Test
    fun myClaimWaitingForTheFinderSaysSo() {
        open("My claims", mine(claim(ownerWaits)), ThemeSetting.DARK)
        chip("Waiting for the finder to confirm")
        // the long chip must not squeeze the message away
        app.ui.onNodeWithText("Approved. A private chat is open to plan the handover.").performScrollTo().assertIsDisplayed()
        neverSays("Claim pending", "Claim approved")
    }

    @Test
    fun myClaimTheFinderConfirmedAsksForYou() {
        open("My claims", mine(claim(Handover(finderConfirmed = true))))
        chip("Waiting for you to confirm")
    }

    @Test
    fun myReportTheOwnerConfirmedAsksForYou() {
        open("My reports", myReport(claim(ownerWaits)))
        reportCardSays("Waiting for you to confirm")
    }

    @Test
    fun myReturnedClaimSaysReturned() {
        open("My claims", mine(returned()))
        chip("Returned")
        neverSays("Claim pending", "Approved")
    }

    private fun responses(claim: Claim) = Dashboard(received = listOf(claim), mine = emptyList(), reports = emptyList())

    @Test
    fun anApprovedResponseSaysClaimApproved() {
        open("Responses", responses(claim(approved)), ThemeSetting.DARK)
        chip("Claim approved")
        neverSays("Claim pending")
    }

    @Test
    fun aResponseWaitingForTheOwnerSaysSo() {
        open("Responses", responses(claim(Handover(finderConfirmed = true))))
        chip("Waiting for the owner to confirm")
        // the long chip wraps under the header instead of squeezing the time away
        app.ui.onNodeWithContentDescription("now").assertIsDisplayed()
        neverSays("Claim pending", "Claim approved")
    }

    @Test
    fun aReturnedResponseSaysReturned() {
        open("Responses", responses(returned()))
        chip("Returned")
        neverSays("Claim pending", "Approved")
    }

    @Test
    fun aRejectedClaimStaysRejected() {
        open("My claims", mine(claim(handover = null, status = ClaimStatus.REJECTED)))
        chip("Not approved")
        neverSays("Claim pending", "Waiting for")
    }

    private fun myReport(claim: Claim) =
        Dashboard(received = listOf(claim), mine = emptyList(), reports = listOf(claim.item!!))

    /** A report card is one button; its label carries the status. */
    private fun reportCardSays(word: String) {
        app.ui.onNodeWithContentDescription("Found: ${tumbler.name}. ", substring = true)
            .performScrollTo()
            .assertContentDescriptionContains(". $word", substring = true)
    }

    @Test
    fun myApprovedReportSaysClaimApproved() {
        open("My reports", myReport(claim(approved)))
        reportCardSays("Claim approved")
        neverSays("Claim pending")
    }

    @Test
    fun myReportWaitingForTheOwnerSaysSo() {
        open("My reports", myReport(claim(Handover(finderConfirmed = true))), ThemeSetting.DARK)
        reportCardSays("Waiting for the owner to confirm")
        neverSays("Claim pending", "Claim approved")
    }

    @Test
    fun myReturnedReportSaysReturned() {
        open("My reports", myReport(returned()))
        reportCardSays("Returned")
        neverSays("Claim pending")
    }
}
