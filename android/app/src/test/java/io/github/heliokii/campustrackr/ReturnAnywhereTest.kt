package io.github.heliokii.campustrackr

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import io.github.heliokii.campustrackr.data.Claim
import io.github.heliokii.campustrackr.data.ClaimStatus
import io.github.heliokii.campustrackr.data.Dashboard
import io.github.heliokii.campustrackr.data.DemoItems
import io.github.heliokii.campustrackr.data.Handover
import io.github.heliokii.campustrackr.data.ItemStatus
import io.github.heliokii.campustrackr.data.Viewer
import io.github.heliokii.campustrackr.theme.ThemeSetting
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

/** Confirming a return from the item screen and the claim cards, at 360dp and 2.0 font scale. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class ReturnAnywhereTest {

    @get:Rule
    val app = AppHarness()

    private val tumbler = DemoItems.items.first { it.name == "Vacuum tumbler, black" }
    private val reports = listOf(
        tumbler.copy(id = "sample-lost", lost = true, name = "Sample item: lost tumbler", status = ItemStatus.ACTIVE),
        tumbler.copy(id = "sample-closed", lost = true, name = "Sample item: closed keys", status = ItemStatus.RESOLVED),
        tumbler.copy(id = "sample-found", lost = false, name = "Sample item: found pen", status = ItemStatus.ACTIVE),
    )
    private var ticked: List<String>? = null

    private fun claim(handover: Handover?, status: ItemStatus = ItemStatus.PENDING_CLAIM) = Claim(
        id = "sample-claim",
        itemId = tumbler.id,
        proof = "Sample proof",
        status = ClaimStatus.APPROVED,
        createdAt = Instant.now(),
        item = tumbler.copy(status = status),
        handover = handover,
    )

    private fun give(finder: Boolean, claim: Claim) {
        app.claims.viewers[tumbler.id] = Viewer(mine = finder, claim = claim)
        app.claims.dashboard = Dashboard(
            received = if (finder) listOf(claim) else emptyList(),
            mine = if (finder) emptyList() else listOf(claim),
            reports = reports,
        )
    }

    /** A stand-in server that follows this student's confirm and undo. */
    private fun serve(finder: Boolean) {
        fun set(mine: Boolean) = give(
            finder,
            claim(if (finder) Handover(finderConfirmed = mine) else Handover(ownerConfirmed = mine)),
        )
        set(false)
        app.chat.onConfirm = { ids ->
            ticked = ids
            set(true)
            false
        }
        app.chat.onWithdraw = { set(false) }
    }

    private fun openItem() {
        app.ui.onNodeWithContentDescription(tumbler.name, substring = true).performScrollTo().performClick()
    }

    private fun openClaims(subTab: String) {
        app.ui.onNodeWithContentDescription("Activity").performClick()
        app.ui.onNodeWithText(subTab).performScrollTo().performClick()
    }

    private fun openSheet() {
        app.ui.onNodeWithText("Mark as returned").performScrollTo().performClick()
        app.ui.waitForIdle()
    }

    private fun confirmInSheet() {
        // the sheet's button is the last "Mark as returned" that can be tapped
        app.ui.onAllNodes(hasText("Mark as returned") and hasClickAction()).onLast().performScrollTo().performClick()
        app.ui.waitForIdle()
    }

    private fun undo(waiting: String, waitingCount: Int) {
        app.ui.onAllNodesWithText(waiting).assertCountEquals(waitingCount)
        app.ui.onAllNodesWithText("Mark as returned").assertCountEquals(0)
        // the click action, not a tap: the confirm toast can sit over Undo for a few seconds
        app.ui.onNodeWithText("Undo").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        app.ui.waitForIdle()
        app.ui.onNodeWithText("Mark as returned").assertExists()
        app.ui.onNodeWithText(waiting).assertDoesNotExist()
    }

    private fun ownerConfirmsWithALostReport() {
        openSheet()
        app.ui.onNodeWithText("Sample item: closed keys", substring = true).assertDoesNotExist()
        app.ui.onNodeWithText("Sample item: found pen", substring = true).assertDoesNotExist()
        val box = app.ui.onNodeWithText("Sample item: lost tumbler", substring = true)
        box.performScrollTo().assertIsOff().performClick()
        box.assertIsOn()
        confirmInSheet()
        assertEquals(listOf("sample-lost"), ticked)
    }

    private fun finderConfirmsWithNoCheckboxes() {
        openSheet()
        app.ui.onNodeWithText("Sample item: lost tumbler", substring = true).assertDoesNotExist()
        confirmInSheet()
        assertEquals(emptyList<String>(), ticked)
    }

    @Test
    fun ownerOnTheItemScreen() {
        serve(finder = false)
        app.launch()
        openItem()
        ownerConfirmsWithALostReport()
        // the status row and the controls both say it
        undo("Waiting for the finder to confirm", waitingCount = 2)
    }

    @Test
    fun finderOnTheItemScreen() {
        serve(finder = true)
        app.launch(ThemeSetting.DARK)
        openItem()
        finderConfirmsWithNoCheckboxes()
        undo("Waiting for the owner to confirm", waitingCount = 2)
    }

    @Test
    fun ownerOnTheClaimCard() {
        serve(finder = false)
        app.launch(ThemeSetting.DARK)
        openClaims("My claims")
        ownerConfirmsWithALostReport()
        undo("Waiting for the finder to confirm", waitingCount = 1)
    }

    @Test
    fun finderOnTheClaimCard() {
        serve(finder = true)
        app.launch()
        openClaims("Responses")
        finderConfirmsWithNoCheckboxes()
        undo("Waiting for the owner to confirm", waitingCount = 1)
    }

    @Test
    fun aReturnedClaimCardHasNoControls() {
        give(finder = false, claim(Handover(finderConfirmed = true, ownerConfirmed = true), ItemStatus.RESOLVED))
        app.launch()
        openClaims("My claims")
        app.ui.onNodeWithText("Returned. This report is now closed.").performScrollTo().assertIsDisplayed()
        app.ui.onNodeWithText("Mark as returned").assertDoesNotExist()
    }

    @Test
    fun someoneOutsideTheHandoverGetsNoControls() {
        give(finder = false, claim(handover = null))
        app.launch()
        openItem()
        app.ui.onNodeWithText("Claim approved.").performScrollTo().assertIsDisplayed()
        app.ui.onNodeWithText("Mark as returned").assertDoesNotExist()
    }
}
