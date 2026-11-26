package io.github.heliokii.campustrackr

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.theme.CampusTrackrTheme
import io.github.heliokii.campustrackr.theme.ThemeSetting
import io.github.heliokii.campustrackr.ui.screens.MapScreen
import io.github.heliokii.campustrackr.ui.screens.PickedPlace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real text sizes, so overlap and "in view" mean something
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class TabChromeTest {

    @get:Rule
    val app = AppHarness()

    @Test
    fun switchingTabsClosesTheSearchKeyboard() {
        app.launch()
        val ui = app.ui
        val search = ui.onNodeWithContentDescription("Search reports")
        search.performScrollTo().performClick()
        search.assertIsFocused() // a focused field is what holds the keyboard open

        ui.onNodeWithContentDescription("Chat").performClick()
        ui.onNodeWithContentDescription("Browse").performClick()
        search.assertIsNotFocused()
    }

    @Test
    fun mapTabKeepsTheHeaderInLight() = mapTabKeepsTheHeader(ThemeSetting.LIGHT)

    @Test
    fun mapTabKeepsTheHeaderInDark() = mapTabKeepsTheHeader(ThemeSetting.DARK)

    private fun mapTabKeepsTheHeader(theme: ThemeSetting) {
        app.launch(theme)
        val ui = app.ui
        ui.onNodeWithContentDescription("Map").performClick()

        // Hidden tabs stay composed, so match the header that is on screen.
        fun shown(label: String): SemanticsNodeInteraction {
            val all = ui.onAllNodesWithContentDescription(label)
            return List(all.fetchSemanticsNodes().size) { all[it] }.single { it.isDisplayed() }
        }
        val wordmark = shown("CampusTrackr home")
        wordmark.assertIsDisplayed()
        shown("Notifications").assertIsDisplayed()

        // The credit sits under the header, and stays uncovered with the building panel dragged all the way up.
        val credit = ui.onNodeWithText("© OpenStreetMap contributors (ODbL)")
        credit.assertIsDisplayed()
        assertTrue(credit.getBoundsInRoot().top >= wordmark.getBoundsInRoot().bottom)
        ui.onNodeWithTag("map-sheet-handle").performTouchInput { swipeUp(startY = centerY, endY = centerY - 2000f) }
        ui.waitForIdle()
        assertTrue(ui.onNodeWithTag("map-sheet").getBoundsInRoot().top >= credit.getBoundsInRoot().bottom)

        shown("Account").performClick()
        ui.onNodeWithText("System follows your phone. The choice stays on this phone.").assertExists()

        app.back()
        shown("CampusTrackr home").performClick()
        ui.onNodeWithText("I lost something").assertExists()
    }

    @Test
    fun pickedFloorKeepsUseThisPlaceInViewInLight() = pickedFloorKeepsUseThisPlaceInView(ThemeSetting.LIGHT)

    @Test
    fun pickedFloorKeepsUseThisPlaceInViewInDark() = pickedFloorKeepsUseThisPlaceInView(ThemeSetting.DARK)

    // The picker is a dialog with its own density, so it is composed directly to get 200% text.
    private fun pickedFloorKeepsUseThisPlaceInView(theme: ThemeSetting) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        Places.load(context)
        val container = AppContainer(context)
        var picked: PickedPlace? = null
        val ui = app.ui
        ui.setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 2.0f),
                LocalInspectionMode provides true,
            ) {
                CampusTrackrTheme(themeSetting = theme) {
                    MapScreen(container = container, pick = true, onPicked = { picked = it }, onCancelPick = {})
                }
            }
        }

        // Building 01 has the longest floor list on campus.
        ui.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasContentDescription("Building 01", substring = true))
        ui.onNodeWithContentDescription("Building 01", substring = true).performClick()
        ui.onNodeWithContentDescription("3rd floor", substring = true).performScrollTo().performClick()

        ui.onNodeWithText("Use this place").assertIsDisplayed().performClick()
        ui.runOnIdle { assertEquals(PickedPlace("bldg-01", 3), picked) }
    }
}
