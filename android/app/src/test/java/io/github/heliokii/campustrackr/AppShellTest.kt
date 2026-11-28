package io.github.heliokii.campustrackr

import androidx.activity.BackEventCompat
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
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
import io.github.heliokii.campustrackr.data.NotificationKind
import io.github.heliokii.campustrackr.data.Viewer
import io.github.heliokii.campustrackr.theme.ThemeSetting
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class AppShellTest {

    @get:Rule
    val app = AppHarness()

    @Test
    fun browseToItemAndBackInLight() = browseToItemAndBack(ThemeSetting.LIGHT)

    @Test
    fun browseToItemAndBackInDark() = browseToItemAndBack(ThemeSetting.DARK)

    @Test
    fun fakeClaimsChatsAndNotificationsReachTheScreens() {
        val item = DemoItems.items.first()
        val claim = Claim(
            id = "sample-claim",
            itemId = item.id,
            proof = "Sample proof",
            status = ClaimStatus.APPROVED,
            createdAt = Instant.now(),
            item = item,
        )
        app.claims.dashboard = Dashboard(received = emptyList(), mine = listOf(claim), reports = emptyList())
        app.claims.viewers[item.id] = Viewer(mine = false, claim = claim)
        app.chat.conversations = listOf(Conversation(claim.id, finder = false, createdAt = Instant.now(), item = item))
        app.launch()
        val ui = app.ui

        ui.onNodeWithContentDescription("Notifications").assertIsDisplayed()
        app.notifications.push(
            AppNotification("sample-n", NotificationKind.CLAIM_APPROVED, item.id, Instant.now(), item.name),
        )
        ui.onNodeWithContentDescription("Notifications, 1 new").assertIsDisplayed()

        // the card: the spoken news names the item too
        ui.onNode(hasContentDescription(item.name, substring = true) and hasClickAction()).performScrollTo().performClick()
        ui.onNodeWithText("Claim approved.").performScrollTo().assertIsDisplayed()
        app.back()

        ui.onNodeWithContentDescription("Activity").performClick()
        ui.onNodeWithText("My claims").performScrollTo().performClick()
        ui.onNodeWithText("Approved. A private chat is open to plan the handover.").performScrollTo().assertIsDisplayed()

        ui.onNodeWithContentDescription("Chat").performClick()
        ui.onNodeWithText("No messages yet. Say hello and pick a place to meet.", useUnmergedTree = true).assertExists()
    }

    @Test
    fun aBackSwipeSlidesTheItemScreenBeforeItCloses() {
        app.launch()
        val ui = app.ui
        ui.onNodeWithContentDescription("Vacuum tumbler, black", substring = true).performScrollTo().performClick()
        val reporter = ui.onNodeWithContentDescription("Reported by a verified student")
        // positionInRoot, not getBoundsInRoot: the line sits below the fold, where bounds clip to an empty box
        val restingLeft = reporter.fetchSemanticsNode().positionInRoot.x

        val dispatcher = ui.activity.onBackPressedDispatcher
        ui.runOnUiThread {
            dispatcher.dispatchOnBackStarted(BackEventCompat(0f, 400f, 0f, BackEventCompat.EDGE_LEFT))
            dispatcher.dispatchOnBackProgressed(BackEventCompat(180f, 400f, 0.5f, BackEventCompat.EDGE_LEFT))
        }
        ui.waitForIdle()
        assertTrue("the item screen follows the swipe", reporter.fetchSemanticsNode().positionInRoot.x > restingLeft)

        ui.runOnUiThread { dispatcher.onBackPressed() }
        ui.waitForIdle()
        reporter.assertDoesNotExist()
    }

    private fun browseToItemAndBack(theme: ThemeSetting) {
        app.launch(theme)
        val ui = app.ui
        ui.onNodeWithText("Lost and found").assertIsDisplayed()

        val card = ui.onNodeWithContentDescription("Vacuum tumbler, black", substring = true)
        card.performScrollTo().performClick()
        ui.onNodeWithContentDescription("Reported by a verified student").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Claim this item").assertExists() // signed in, not "Sign in to claim"

        app.back()
        ui.onNodeWithContentDescription("Reported by a verified student").assertDoesNotExist()
        card.assertIsDisplayed()
    }
}
