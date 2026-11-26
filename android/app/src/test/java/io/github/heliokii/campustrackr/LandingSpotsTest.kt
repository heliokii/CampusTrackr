package io.github.heliokii.campustrackr

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.navigation.AppRoute
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

/** Where a student ends up after filing a report or deleting their account, and where Back goes from there. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class LandingSpotsTest {

    @get:Rule
    val app = AppHarness()

    private val ui get() = app.ui

    @Test
    fun filedFromTheBrowseTabBarBackGoesToBrowseAndTheFormIsFresh() {
        app.launch()
        tab("Report").performClick()
        ui.onNodeWithContentDescription("I found something.", substring = true).performScrollTo().performClick()
        fillAndSubmit()

        assertOnTheNewReport()
        app.back()
        ui.onNodeWithText("Lost and found").assertIsDisplayed()

        tab("Report").performClick()
        ui.onNodeWithText("Lost or found?").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun aReportStartedFromHomeViaAccountGoesBackToAccount() {
        app.launch()
        openHomeFromAccount()
        ui.onNodeWithText("I found something").performScrollTo().performClick()
        ui.onNodeWithText("What did you find?").performScrollTo().assertIsDisplayed()

        app.back()
        ui.onNodeWithText("How it gets back").assertExists()
        app.back()
        ui.onNodeWithText("Delete account").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun aGuestWhoSignsInOnTheWayStillGoesBackToHome() {
        app.launch(start = AppRoute.Home, guest = true)
        ui.onNodeWithText("I found something").performScrollTo().performClick()
        app.signIn()
        ui.onNodeWithText("What did you find?").performScrollTo().assertIsDisplayed()

        app.back()
        ui.onNodeWithText("How it gets back").assertExists()
    }

    @Test
    fun filedFromAnItemScreenBackGoesToThatItemThenBrowse() {
        app.launch()
        val card = hasContentDescription("Scientific calculator", substring = true)
        ui.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(card)
        ui.onNode(card).performClick()
        ui.onNodeWithText("Report it found").performScrollTo().performClick()
        fillAndSubmit(nameFilledIn = true)

        assertOnTheNewReport()
        app.back()
        ui.onNodeWithText("Report it found").performScrollTo().assertIsDisplayed()
        app.back()
        ui.onNode(card).assertIsDisplayed() // Browse, still scrolled where the student left it

        tab("Report").performClick()
        ui.onNodeWithText("Lost or found?").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun aShortcutTappedWhileSendingIsOnTheFormOnceSent() {
        val sending = CompletableDeferred<Unit>()
        app.whileSending = { sending.await() }
        app.launch()
        tab("Report").performClick()
        ui.onNodeWithContentDescription("I found something.", substring = true).performScrollTo().performClick()
        fillAndSubmit()

        tab("Browse").performClick()
        val card = hasContentDescription("Scientific calculator", substring = true)
        ui.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(card)
        ui.onNode(card).performClick()
        ui.onNodeWithText("Report it found").performScrollTo().performClick()
        ui.runOnUiThread { sending.complete(Unit) }
        ui.waitForIdle()

        ui.onNodeWithText("Report filed.").assertIsDisplayed()
        // The Report tab behind holds the same form, so ask for the one on screen.
        assertTrue(onScreen(hasText("What did you find?")))
        assertTrue(onScreen(hasText("Scientific calculator", substring = true)))
    }

    /** A form left half-filled on the Report tab must not take Back away from the screens opened over it. */
    @Test
    fun backStillLandsOnAccountAfterTheReportTabWasUsed() {
        app.launch()
        tab("Report").performClick()
        tab("Browse").performClick()
        openHomeFromAccount()
        ui.onNodeWithText("I found something").performScrollTo().performClick()

        app.back()
        ui.onNodeWithText("How it gets back").assertExists()
        app.back()
        ui.onNodeWithText("Delete account").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun backFromASearchShortcutReturnsToTheSearch() {
        app.launch()
        search("violin")
        ui.onNodeWithText("Report it lost").performScrollTo().performClick()
        ui.onNodeWithText("What did you lose?").performScrollTo().assertIsDisplayed()

        app.back()
        ui.onNodeWithText("Lost and found").assertIsDisplayed()
        ui.onNode(hasText("violin") and hasSetTextAction()).assertExists()
    }

    @Test
    fun aGuestsSearchShortcutReturnsToTheSearchAfterSignIn() {
        app.launch(guest = true)
        search("violin")
        ui.onNodeWithText("Report it lost").performScrollTo().performClick()
        app.signIn()
        ui.onNodeWithText("What did you lose?").performScrollTo().assertIsDisplayed()

        app.back()
        ui.onNode(hasText("violin") and hasSetTextAction()).assertExists()
    }

    @Test
    fun anAbandonedShortcutLeavesTheReportTabOnStepOne() {
        app.launch()
        openHomeFromAccount()
        ui.onNodeWithText("I found something").performScrollTo().performClick()
        ui.onNodeWithText("What did you find?").performScrollTo().assertIsDisplayed()
        app.back() // Home
        app.back() // Account
        app.back() // Browse

        tab("Report").performClick()
        ui.onNodeWithText("Lost or found?").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun filedFromAnotherTabBackGoesToThatTab() {
        app.launch()
        tab("Activity").performClick()
        tab("Report").performClick()
        ui.onNodeWithContentDescription("I found something.", substring = true).performScrollTo().performClick()
        fillAndSubmit()

        assertOnTheNewReport()
        app.back()
        tab("Activity").assertIsSelected()
    }

    @Test
    fun deletingTheAccountLandsOnBrowseWithNothingBehindIt() {
        app.launch()
        ui.onNodeWithContentDescription("Account").performClick()
        ui.onNodeWithText("Delete account").performScrollTo().performClick()
        ui.onNodeWithText("Delete my account").performScrollTo().performClick()
        ui.waitForIdle()

        ui.onNodeWithText("Your account is deleted.").assertIsDisplayed()
        tab("Browse").assertIsSelected()
        ui.onNodeWithText("Sign in").assertIsDisplayed() // only the header's button: no sign-in screen on top

        app.back()
        assertTrue(ui.activity.isFinishing)
    }

    @Test
    fun aDeleteTheServerRefusesDoesNotBlameTheConnection() {
        app.account.onDelete = { error("404 Not Found") }
        deleteAccount()

        ui.onNodeWithText("Couldn't delete the account. Try again later.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun aDeleteWithNoConnectionSaysSo() {
        app.account.onDelete = { throw IOException() }
        deleteAccount()

        ui.onNodeWithText("Couldn't delete the account. Check your connection and try again.")
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun theAccountStatsAreReadOutWithSingularAndPluralWords() {
        app.account.profile = app.account.profile.copy(reports = 1, returned = 1, claims = 2)
        app.launch()
        ui.onNodeWithContentDescription("Account").performClick()

        ui.onNodeWithContentDescription("1 report filed").assertExists()
        ui.onNodeWithContentDescription("1 item returned").assertExists()
        ui.onNodeWithContentDescription("2 claims made").assertExists()
    }

    private fun deleteAccount() {
        app.launch()
        ui.onNodeWithContentDescription("Account").performClick()
        ui.onNodeWithText("Delete account").performScrollTo().performClick()
        ui.onNodeWithText("Delete my account").performScrollTo().performClick()
        ui.waitForIdle()
    }

    private fun onScreen(matcher: SemanticsMatcher): Boolean {
        val all = ui.onAllNodes(matcher)
        return List(all.fetchSemanticsNodes().size) { all[it] }.any { it.isDisplayed() }
    }

    private fun openHomeFromAccount() {
        // Browse's header comes first; the hidden Report tab has one too.
        ui.onAllNodes(hasContentDescription("Account")).onFirst().performClick()
        ui.onNodeWithText("About CampusTrackr").performScrollTo().performClick()
    }

    private fun search(words: String) {
        ui.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasSetTextAction())
        ui.onNode(hasSetTextAction()).performTextInput(words)
        ui.waitForIdle()
        ui.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText("Report it lost"))
    }

    /** A bottom bar item; the open screen can carry the same label. */
    private fun tab(label: String) =
        ui.onNode(hasContentDescription(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))

    /** From step 2 of the report form to "Submit report". */
    private fun fillAndSubmit(nameFilledIn: Boolean = false) {
        if (!nameFilledIn) ui.onNodeWithContentDescription("Item name").performScrollTo().performTextInput("Sample item")
        ui.onNodeWithText("Bottles and containers").performScrollTo().performClick()
        ui.onNodeWithText("Next").performScrollTo().performClick()

        ui.onNodeWithContentDescription("Building: Choose a building").performScrollTo().performClick()
        val building = Places.buildingById("cics")!!
        ui.onNodeWithText(building.label).performClick()
        ui.waitForIdle()
        ui.onNodeWithContentDescription("1st floor").performScrollTo().performClick()
        ui.onNodeWithText("Next").performScrollTo().performClick()

        ui.onNodeWithText("Submit report").performScrollTo().performClick()
        ui.waitForIdle()
    }

    private fun assertOnTheNewReport() {
        ui.onNodeWithText("Report filed.").assertIsDisplayed()
        ui.onNodeWithContentDescription("Reported by a verified student").performScrollTo().assertIsDisplayed()
    }
}
