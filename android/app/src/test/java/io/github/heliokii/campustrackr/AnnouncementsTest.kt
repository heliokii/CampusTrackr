package io.github.heliokii.campustrackr

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import io.github.heliokii.campustrackr.data.AppNotification
import io.github.heliokii.campustrackr.data.ChatMessage
import io.github.heliokii.campustrackr.data.Conversation
import io.github.heliokii.campustrackr.data.DemoItems
import io.github.heliokii.campustrackr.data.Format
import io.github.heliokii.campustrackr.data.NotificationKind
import io.github.heliokii.campustrackr.navigation.AppRoute
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

/** What a screen reader hears: live status changes, and chat message labels. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class AnnouncementsTest {

    @get:Rule
    val app = AppHarness()

    private val item = DemoItems.items.first()

    private fun notice(id: String, kind: NotificationKind) =
        AppNotification(id, kind, item.id, Instant.now(), item.name, other = "finder")

    private val polite = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    private fun announced(text: String) =
        app.ui.onAllNodes(polite and hasContentDescription(text, substring = true))

    private fun push(n: AppNotification) {
        app.notifications.push(n)
        app.ui.waitForIdle()
    }

    @Test
    fun statusChangesAreAnnouncedWhenTheyArrive() {
        app.notifications.add(notice("sample-old", NotificationKind.CLAIM_RECEIVED))
        app.launch()
        // what was already there when the app opened is not news
        announced("Someone claimed").assertCountEquals(0)

        push(notice("sample-1", NotificationKind.CLAIM_APPROVED))
        announced("Your claim on ${item.name} was approved.").assertCountEquals(1)

        push(notice("sample-2", NotificationKind.RETURN_CONFIRMED))
        announced("The finder confirmed the return of ${item.name}. Confirm it too.").assertCountEquals(1)

        push(notice("sample-3", NotificationKind.RETURNED))
        announced("Both sides confirmed the return of ${item.name}.").assertCountEquals(1)
    }

    @Test
    fun anAnnouncementReachesAScreenOpenedOverTheTabs() {
        app.launch(start = AppRoute.ItemDetail(item.id))

        push(notice("sample-1", NotificationKind.CLAIM_APPROVED))

        announced("Your claim on ${item.name} was approved.").assertCountEquals(1)
    }

    @Test
    fun theSameNewsTwiceIsSpokenTwice() {
        app.launch()
        val text = "The finder confirmed the return of ${item.name}. Confirm it too."

        push(notice("sample-1", NotificationKind.RETURN_CONFIRMED))
        val first = spoken(text)
        push(notice("sample-2", NotificationKind.RETURN_CONFIRMED))

        // a live region only speaks when its text changes
        assert(spoken(text) != first)
    }

    private fun spoken(text: String): String =
        announced(text).fetchSemanticsNodes().single().config[SemanticsProperties.ContentDescription].single()

    @Test
    fun messageLabelsDoNotDoublePunctuation() {
        // 3 hours back: "now" vs "1 second ago" flips with CI speed, "3 hours ago" doesn't.
        val at = Instant.now().minusSeconds(3 * 3600)
        app.chat.conversations = listOf(
            Conversation(
                "sample-claim",
                finder = false,
                createdAt = at,
                item = item,
                messages = listOf(
                    ChatMessage("sample-m2", "Can we meet at the lobby?", mine = false, createdAt = at),
                    ChatMessage("sample-m1", "See you there", mine = true, createdAt = at),
                ),
            ),
        )
        app.launch()
        app.ui.onNodeWithContentDescription("Chat").performClick()
        app.ui.onNodeWithContentDescription(
            "Chat about ${item.name}. Approved. The finder: Can we meet at the lobby? ${Format.relativeTime(at)}",
        ).assertExists().performClick()

        val whenStr = Format.formatWhen(at)
        app.ui.onNodeWithContentDescription("The finder: Can we meet at the lobby? $whenStr").assertExists()
        app.ui.onNodeWithContentDescription("You: See you there. $whenStr").assertExists()
    }
}
