package io.github.heliokii.campustrackr

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import io.github.heliokii.campustrackr.navigation.AppRoute
import io.github.heliokii.campustrackr.theme.ThemeSetting
import io.github.heliokii.campustrackr.ui.common.BOTTOM_TABS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The shared chrome at 360dp with 200% text (the harness's font scale): nothing clipped or broken mid-word. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real text sizes, so clipping means something
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class LargeTextTest {

    @get:Rule
    val app = AppHarness()

    /** Asserts the [text] on screen that matches [where] shows every character on one line, inside its box. */
    private fun assertWhole(text: String, where: SemanticsMatcher? = null) {
        val matcher = if (where == null) hasText(text) else hasText(text) and where
        val all = app.ui.onAllNodes(matcher, useUnmergedTree = true)
        // Hidden tabs stay composed, so take the one on screen.
        val node = List(all.fetchSemanticsNodes().size) { all[it] }.first { it.isDisplayed() }
        val layouts = mutableListOf<TextLayoutResult>()
        node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        assertEquals("$text wraps", 1, layout.lineCount)
        assertEquals("$text is cut short", text.length, layout.getLineEnd(0, visibleEnd = true))
        val width = layout.getLineRight(0) - layout.getLineLeft(0)
        assertTrue("$text is ${width}px wide in ${layout.size.width}px", width <= layout.size.width + 1f)
    }

    private fun assertChromeWhole() {
        assertWhole("CampusTrackr", hasAnyAncestor(hasContentDescription("CampusTrackr home")))
        BOTTOM_TABS.forEach { assertWhole(it.label, hasAnyAncestor(hasContentDescription(it.label))) }
    }

    @Test
    fun headerAndBottomBarFitSignedInInLight() {
        app.launch(ThemeSetting.LIGHT)

        assertChromeWhole()
        // The current tab's label is heavier; "Activity" is the longest.
        app.ui.onNodeWithContentDescription("Activity").performClick()
        assertChromeWhole()
    }

    @Test
    fun headerAndBottomBarFitAGuestInDark() {
        // The Sign in button grows with the text, leaving the wordmark the least room.
        app.launch(ThemeSetting.DARK, guest = true)

        assertChromeWhole()
    }

    @Test
    fun theHomeWordmarkFits() {
        app.launch(start = AppRoute.Home)

        assertWhole("CampusTrackr")
    }
}
