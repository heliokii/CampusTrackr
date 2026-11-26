package io.github.heliokii.campustrackr

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.heliokii.campustrackr.data.AppNotification
import io.github.heliokii.campustrackr.data.Claim
import io.github.heliokii.campustrackr.data.ClaimStatus
import io.github.heliokii.campustrackr.data.Dashboard
import io.github.heliokii.campustrackr.data.DemoItems
import io.github.heliokii.campustrackr.data.NotificationKind
import io.github.heliokii.campustrackr.theme.ThemeSetting
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

/** Which sub-tab the Activity tab (`/manage-dashboard`) opens on. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class ActivityTabTest {

    @get:Rule
    val app = AppHarness()

    private fun claim(status: ClaimStatus) = Claim(
        id = "sample-claim-$status",
        itemId = DemoItems.items.first().id,
        proof = "Sample proof",
        status = status,
        createdAt = Instant.now(),
        item = DemoItems.items.first(),
    )

    private fun openActivity(
        received: List<Claim> = emptyList(),
        mine: List<Claim> = emptyList(),
        theme: ThemeSetting = ThemeSetting.LIGHT,
    ) {
        app.claims.dashboard = Dashboard(received = received, mine = mine, reports = emptyList())
        app.launch(theme)
        app.ui.onNodeWithContentDescription("Activity").performClick()
    }

    private fun subTab(label: String) = app.ui.onNodeWithText(label)

    @Test
    fun onlyClaimsLandsOnMyClaims() {
        openActivity(mine = listOf(claim(ClaimStatus.PENDING)))

        subTab("My claims").assertIsSelected()
        app.ui.onNodeWithText("Waiting for the finder to check your proof.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun aWaitingClaimLandsOnResponsesEvenWithMyOwnClaimsInDark() {
        openActivity(
            received = listOf(claim(ClaimStatus.PENDING)),
            mine = listOf(claim(ClaimStatus.APPROVED)),
            theme = ThemeSetting.DARK,
        )

        subTab("Responses").assertIsSelected()
        app.ui.onNodeWithText("Approve claim").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun nothingLandsOnTheEmptyResponses() {
        openActivity()

        subTab("Responses").assertIsSelected()
        app.ui.onNodeWithText("No claims on your reports yet.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun thePickedSubTabStaysThroughTabSwitchesAndReloads() {
        openActivity(mine = listOf(claim(ClaimStatus.PENDING)))
        subTab("My reports").performScrollTo().performClick()

        app.ui.onNodeWithContentDescription("Browse").performClick()
        app.notifications.push(
            AppNotification("sample-n", NotificationKind.CLAIM_APPROVED, "sample-item", Instant.now(), "Sample item"),
        )
        app.ui.onNodeWithContentDescription("Activity").performClick()

        subTab("My reports").assertIsSelected()
    }

    private fun tapClaimReceived() {
        app.notifications.push(
            AppNotification("sample-claimed", NotificationKind.CLAIM_RECEIVED, "sample-item", Instant.now(), "Sample item"),
        )
        app.ui.waitForIdle()
        // Hidden tabs stay composed, so tap the bell that is on screen.
        val bells = app.ui.onAllNodesWithContentDescription("Notifications, 1 new")
        List(bells.fetchSemanticsNodes().size) { bells[it] }.first { it.isDisplayed() }.performClick()
        app.ui.onNodeWithContentDescription("New. Someone claimed", substring = true).performClick()
        app.ui.waitForIdle()
    }

    @Test
    fun tappingAClaimOnMyReportLandsOnResponsesWhateverWasPicked() {
        openActivity(mine = listOf(claim(ClaimStatus.PENDING)))
        app.ui.onNodeWithContentDescription("Browse").performClick()

        tapClaimReceived()

        subTab("Responses").assertIsSelected()
    }

    @Test
    fun theBellOnActivityItselfAlsoGoesToResponses() {
        openActivity(mine = listOf(claim(ClaimStatus.PENDING)))

        tapClaimReceived()

        subTab("Responses").assertIsSelected()
    }

    @Test
    fun theEmptyBellSaysItCoversReturnsToo() {
        app.launch()
        app.ui.onNodeWithContentDescription("Notifications").performClick()

        app.ui.onNodeWithText(
            "Nothing yet. You'll hear here when someone claims your report, the finder replies to your claim, " +
                "or a return is confirmed.",
        ).assertExists()
    }

    @Test
    fun anEmptyFirstLoadPicksAgainOnceThereIsSomething() {
        openActivity()
        app.ui.onNodeWithContentDescription("Browse").performClick()

        app.claims.dashboard = Dashboard(received = emptyList(), mine = listOf(claim(ClaimStatus.PENDING)), reports = emptyList())
        app.ui.onNodeWithContentDescription("Activity").performClick()
        app.ui.waitForIdle()

        subTab("My claims").assertIsSelected()
    }
}
