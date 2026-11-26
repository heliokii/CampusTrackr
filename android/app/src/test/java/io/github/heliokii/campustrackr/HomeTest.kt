package io.github.heliokii.campustrackr

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.heliokii.campustrackr.navigation.AppRoute
import io.github.heliokii.campustrackr.theme.ThemeSetting
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class HomeTest {

    @get:Rule
    val app = AppHarness()

    private val ui get() = app.ui

    private fun tap(text: String) {
        ui.onNodeWithText(text).performScrollTo().performClick()
        ui.waitForIdle()
    }

    /** The tabs behind are kept composed but not placed, so only the wordmark on screen counts as displayed. */
    private fun tapWordmark() {
        val all = ui.onAllNodesWithContentDescription("CampusTrackr home")
        List(all.fetchSemanticsNodes().size) { all[it] }.first { it.isDisplayed() }.performClick()
        ui.waitForIdle()
    }

    private fun assertSegment(label: String) {
        ui.onNode(hasText(label) and isSelectable()).assertIsSelected()
    }

    @Test
    fun iLostSomethingOpensBrowseOnFoundWithReportItLostOnHand() {
        app.launch(start = AppRoute.Home, guest = true)

        tap("I lost something")

        assertSegment("Found")
        ui.onNodeWithText("Report it lost").performScrollTo().assertIsDisplayed()
        assert(app.container.settings.seenHome)
    }

    @Test
    fun anEmptyUnsearchedListDoesNotAskForOtherWords() {
        app.items = app.items.filter { it.lost }
        app.launch(start = AppRoute.Home, guest = true)

        tap("I lost something")

        ui.onNodeWithText("No found reports yet.").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Check back later, or report it lost so the finder can find you.").assertExists()
        ui.onNodeWithText("Try other words", substring = true).assertDoesNotExist()
    }

    @Test
    fun iFoundSomethingOpensStep2() {
        app.launch(start = AppRoute.Home)

        tap("I found something")

        ui.onNodeWithText("What did you find?").assertIsDisplayed()
        assert(app.container.settings.seenHome)
    }

    @Test
    fun aGuestWhoFoundSomethingLandsOnStep2AfterSigningInAndOnlyThenHasSeenHome() {
        app.launch(ThemeSetting.DARK, start = AppRoute.Home, guest = true)

        tap("I found something")
        ui.onNodeWithText("Sign in to claim and report").assertIsDisplayed()
        // Closing the app here shows Home again.
        assert(!app.container.settings.seenHome)

        app.back()
        ui.onNodeWithText("I found something").assertExists()
        assert(!app.container.settings.seenHome)

        tap("I found something")
        app.signIn()
        ui.onNodeWithText("What did you find?").assertIsDisplayed()
        assert(app.container.settings.seenHome)
    }

    @Test
    fun signingInFromTheHeaderLeavesHomeUnseen() {
        app.launch(guest = true)
        ui.onNodeWithText("Sign in").performClick()
        ui.onNodeWithText("Sign in to claim and report").assertIsDisplayed()

        app.signIn()

        ui.onNodeWithText("Sign in to claim and report").assertDoesNotExist()
        assert(!app.container.settings.seenHome)
    }

    @Test
    fun openingTheAppOnHomeDoesNotCountAsSeen() {
        app.launch(start = AppRoute.Home)

        assert(!app.container.settings.seenHome)
    }

    @Test
    fun theWordmarkOpensHomeFromBrowseReportActivityAndChat() {
        app.launch()

        listOf("Browse", "Map", "Report", "Activity", "Chat").forEach { tab ->
            ui.onNodeWithContentDescription(tab).performClick()
            ui.waitForIdle()
            // The tabs behind are kept composed but not placed, so only the one on screen is displayed.
            tapWordmark()
            ui.onNodeWithText("I found something").assertExists()
            app.back()
            ui.onNodeWithText("I found something").assertDoesNotExist()
        }
    }

    @Test
    fun backFromHomeIsNotTakenByAReportLeftOnALaterStep() {
        app.launch()
        ui.onNodeWithContentDescription("Report").performClick()
        ui.onNodeWithText("I found something", useUnmergedTree = true).performScrollTo().performClick()
        ui.onNodeWithText("What did you find?").assertIsDisplayed()
        ui.onNodeWithContentDescription("Browse").performClick()
        tapWordmark()
        ui.waitForIdle()

        app.back()

        ui.onNodeWithText("How it gets back").assertDoesNotExist()
        ui.onNodeWithText("Lost and found").assertIsDisplayed()
    }
}
