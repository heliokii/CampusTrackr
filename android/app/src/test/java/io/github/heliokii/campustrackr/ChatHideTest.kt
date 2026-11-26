package io.github.heliokii.campustrackr

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import io.github.heliokii.campustrackr.data.ChatMessage
import io.github.heliokii.campustrackr.data.Conversation
import io.github.heliokii.campustrackr.data.DemoItems
import io.github.heliokii.campustrackr.data.ItemStatus
import io.github.heliokii.campustrackr.theme.ThemeSetting
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

/** Swiping a row on Chats hides that chat from this student's list. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class ChatHideTest {

    @get:Rule
    val app = AppHarness()

    private val item = DemoItems.items.first().copy(status = ItemStatus.PENDING_CLAIM)
    private val chat = Conversation("sample-claim", finder = false, createdAt = Instant.now().minusSeconds(60), item = item)

    private fun openChats(theme: ThemeSetting = ThemeSetting.LIGHT) {
        app.chat.conversations = listOf(chat)
        app.launch(theme)
        app.ui.onNodeWithContentDescription("Chat").performClick()
    }

    private fun row(): SemanticsNodeInteraction =
        app.ui.onNodeWithContentDescription("Chat about ${item.name}.", substring = true)

    private fun swipe(left: Boolean = true) {
        row().performScrollTo().performTouchInput { if (left) swipeLeft() else swipeRight() }
        app.ui.waitForIdle()
    }

    private fun handovers() = app.ui.onNodeWithContentDescription("Handovers to plan", substring = true)

    @Test
    fun swipingLeftHidesTheChatAndOffersUndo() {
        openChats()

        swipe(left = true)

        row().assertDoesNotExist()
        handovers().assertDoesNotExist()
        app.ui.onNodeWithText("Chat hidden.").assertIsDisplayed()
        app.ui.onNodeWithText("No chats in your list.").assertExists()

        app.ui.onNodeWithText("Undo").assertHeightIsAtLeast(48.dp).performClick()
        app.ui.waitForIdle()

        row().assertExists()
        handovers().assertExists()
    }

    @Test
    fun swipingRightHidesItTooInTheDark() {
        openChats(ThemeSetting.DARK)

        swipe(left = false)

        row().assertDoesNotExist()
        app.ui.onNodeWithText("Chat hidden.").assertIsDisplayed()
    }

    @Test
    fun aScreenReaderGetsAHideChatAction() {
        openChats()

        val action = row().fetchSemanticsNode().config[SemanticsActions.CustomActions].single { it.label == "Hide chat" }
        app.ui.runOnUiThread { action.action() }
        app.ui.waitForIdle()

        row().assertDoesNotExist()
        app.ui.onNodeWithText("Chat hidden.").assertIsDisplayed()
    }

    @Test
    fun aNewMessageBringsAHiddenChatBack() {
        openChats()
        swipe()

        val message = ChatMessage("sample-new", "Sample message", mine = false, createdAt = Instant.now().plusSeconds(5))
        app.chat.conversations = app.chat.conversations.map { it.copy(messages = listOf(message)) }
        app.fire()

        row().assertExists()
    }

    @Test
    fun aHideThatFailsKeepsTheChat() {
        app.chat.onHide = { error("offline") }
        openChats()

        swipe()

        row().assertIsDisplayed()
        app.ui.onNodeWithText("Couldn't hide that chat. Check your connection and try again.").assertIsDisplayed()
    }
}
