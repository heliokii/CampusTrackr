package io.github.heliokii.campustrackr

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import io.github.heliokii.campustrackr.data.ChatMessage
import io.github.heliokii.campustrackr.data.Conversation
import io.github.heliokii.campustrackr.data.DemoItems
import io.github.heliokii.campustrackr.data.ItemStatus
import io.github.heliokii.campustrackr.navigation.AppRoute
import io.github.heliokii.campustrackr.theme.ThemeSetting
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

/** The open chat follows the other side's confirm and undo, in the whole app at 360dp and 2.0 font scale. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class ReturnLiveTest {

    @get:Rule
    val app = AppHarness()

    private val at = Instant.parse("2026-11-26T06:14:00Z")
    private val chat = Conversation(
        claimId = "sample-claim",
        finder = true,
        createdAt = Instant.parse("2026-11-26T00:00:00Z"),
        item = DemoItems.items.first { !it.lost }.copy(status = ItemStatus.PENDING_CLAIM),
        // enough messages to fill the screen, so a new line at the end has to be scrolled to
        messages = (30 downTo 1).map {
            ChatMessage("m$it", "Sample message $it", mine = it % 2 == 0, createdAt = at.minusSeconds(600L - it))
        },
    )
    private val theirs = "The owner marked this returned · Nov 26, 2:14 PM"

    private fun open(start: Conversation, theme: ThemeSetting = ThemeSetting.LIGHT) {
        app.chat.conversations = listOf(start)
        app.launch(theme, start = AppRoute.ChatThread(start.claimId))
    }

    private fun serverSays(next: Conversation) {
        app.chat.conversations = listOf(next)
        app.fire()
    }

    @Test
    fun theOtherSidesConfirmAndUndoShowUpByThemselves() {
        open(chat)
        app.ui.onNodeWithText(theirs).assertDoesNotExist()

        serverSays(chat.copy(ownerConfirmedAt = at))
        // the whole line, not a sliver: it arrived below the last message and must be scrolled to
        val line = app.ui.onNodeWithText(theirs).assertIsDisplayed()
        val shown = line.getBoundsInRoot()
        val full = line.getUnclippedBoundsInRoot()
        assertEquals((full.bottom - full.top).value, (shown.bottom - shown.top).value, 1f)
        app.ui.onNodeWithContentDescription("Step 03 / 04 · You to confirm").assertExists()

        serverSays(chat)
        app.ui.onNodeWithText(theirs).assertDoesNotExist()
        app.ui.onNodeWithContentDescription("Step 03 / 04 · Approved").assertExists()
    }

    private fun undoIsAButton(theme: ThemeSetting) {
        open(chat.copy(finderConfirmedAt = at, messages = emptyList()), theme)
        app.ui.onNodeWithText("You marked this returned · Nov 26, 2:14 PM").assertIsDisplayed()
        app.ui.onNodeWithText("Waiting for the owner to confirm").assertIsDisplayed()
        app.ui.onNodeWithText("Undo").assertIsDisplayed().assertHasClickAction()
            .assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun undoInLight() = undoIsAButton(ThemeSetting.LIGHT)

    @Test
    fun undoInDark() = undoIsAButton(ThemeSetting.DARK)
}
