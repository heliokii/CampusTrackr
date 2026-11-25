package io.github.heliokii.campustrackr

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import io.github.heliokii.campustrackr.data.Backend
import io.github.heliokii.campustrackr.data.DemoItems
import io.github.heliokii.campustrackr.data.MatchKind
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.theme.CampusTrackrTheme
import io.github.heliokii.campustrackr.theme.ThemeSetting
import io.github.heliokii.campustrackr.ui.common.BottomBar
import io.github.heliokii.campustrackr.ui.common.ItemCard
import io.github.heliokii.campustrackr.ui.screens.AuthScreen
import io.github.heliokii.campustrackr.ui.screens.BrowseScreen
import io.github.heliokii.campustrackr.ui.screens.ForgotPasswordScreen
import io.github.heliokii.campustrackr.ui.screens.HomeScreen
import io.github.heliokii.campustrackr.ui.screens.ItemScreen
import io.github.heliokii.campustrackr.ui.screens.NotFoundScreen
import io.github.heliokii.campustrackr.ui.signature.FloorPicker
import io.github.heliokii.campustrackr.ui.signature.FoundTag
import io.github.heliokii.campustrackr.ui.signature.MatchReason
import io.github.heliokii.campustrackr.ui.signature.OfflineBanner
import io.github.heliokii.campustrackr.ui.signature.ReturnPath
import io.github.heliokii.campustrackr.ui.signature.Segmented
import io.github.heliokii.campustrackr.ui.signature.StatusTag
import io.github.heliokii.campustrackr.ui.signature.Ticket
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class UiScreensTest {

    @get:Rule
    val rule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        Backend.setDemoForTesting(true)
        context = ApplicationProvider.getApplicationContext()
        Places.load(context)
    }

    @After
    fun tearDown() {
        Backend.setDemoForTesting(null)
    }

    private fun setHost(
        theme: ThemeSetting = ThemeSetting.LIGHT,
        fontScale: Float = 1.0f,
        content: @Composable () -> Unit,
    ) {
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = base.density, fontScale = fontScale),
            ) {
                CampusTrackrTheme(themeSetting = theme) {
                    Box(modifier = Modifier.width(360.dp)) {
                        content()
                    }
                }
            }
        }
    }

    @Composable
    private fun SignatureShowcase() {
        val sample = DemoItems.items.first()
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Ticket(mark = { Text("?") }, label = "Found · CICS · 3F", count = "2 hours ago")
            FoundTag(
                rows = listOf(
                    "Category" to "Bottles and containers",
                    "Where" to "Albert Einstein Building, 1st floor",
                ),
            )
            FoundTag(lost = true, rows = listOf("Status" to "Waiting for its owner"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusTag(lost = false)
                StatusTag(lost = true)
            }
            FloorPicker(levels = 4, value = 3, onChanged = {})
            ReturnPath(step = 3)
            MatchReason(words = listOf("tumbler"))
            Segmented(labels = listOf("All", "Found", "Lost"), value = 0, onChanged = {})
            OfflineBanner("Saved from 5 minutes ago · offline")
            ItemCard(item = sample, onTap = {}, matched = listOf("tumbler"), kind = MatchKind.WORDS)
            BottomBar(index = 0, onTap = {})
        }
    }

    @Test
    fun ticketReadsLabelAndCountNotMark() {
        setHost {
            Ticket(mark = { Text("?") }, label = "Open reports", count = "13")
        }
        rule.onNodeWithContentDescription("Open reports, 13").assertExists()
        rule.onNodeWithText("?").assertDoesNotExist()
    }

    @Test
    fun signatureWidgetsRenderInLight360dpLargeFont() {
        setHost(theme = ThemeSetting.LIGHT, fontScale = 2.0f) { SignatureShowcase() }
        rule.onNodeWithText("FOUND").assertExists()
        rule.onNodeWithText("LOST").assertExists()
        rule.onNodeWithContentDescription("Browse").assertExists()
    }

    @Test
    fun signatureWidgetsRenderInDark360dpLargeFont() {
        setHost(theme = ThemeSetting.DARK, fontScale = 2.0f) { SignatureShowcase() }
        rule.onNodeWithText("FOUND").assertExists()
        rule.onNodeWithText("LOST").assertExists()
        rule.onNodeWithContentDescription("Browse").assertExists()
    }

    @Test
    fun homeScreenRendersInLightLargeFont() {
        val container = AppContainer(context)
        setHost(theme = ThemeSetting.LIGHT, fontScale = 2.0f) {
            HomeScreen(
                settings = container.settings,
                canPop = true,
                onPop = {},
                onLost = {},
                onFound = {},
            )
        }
        rule.onNodeWithText("I lost something").assertExists()
    }

    @Test
    fun browseScreenRendersInDarkMode() {
        val container = AppContainer(context)
        setHost(theme = ThemeSetting.DARK) {
            BrowseScreen(
                container = container,
                initialBuilding = null,
                initialFloor = null,
                onOpenItem = {},
                onOpenReport = { _, _ -> },
                onOpenAuth = {},
                onOpenAccount = {},
                onOpenDashboard = {},
                onHome = {},
            )
        }
        rule.waitForIdle()
        rule.onNodeWithText("Lost and found").assertIsDisplayed()
    }

    @Test
    fun itemScreenRendersInDemoMode() {
        val container = AppContainer(context)
        setHost(theme = ThemeSetting.LIGHT) {
            ItemScreen(
                id = DemoItems.items.first().id,
                container = container,
                canPop = true,
                onPop = {},
                onHome = {},
                onOpenItem = {},
                onOpenReport = { _, _ -> },
                onOpenAuth = {},
                onOpenDashboard = {},
                onOpenChat = {},
                onBackToBrowse = {},
                onToast = {},
            )
        }
        rule.waitForIdle()
        rule.onNodeWithText(DemoItems.items.first().name).assertExists()
    }

    @Test
    fun authScreenRendersInDemoMode() {
        val container = AppContainer(context)
        setHost(theme = ThemeSetting.LIGHT) {
            AuthScreen(
                auth = container.auth,
                canPop = true,
                onPop = {},
                onHome = {},
                onForgotPassword = {},
                onToast = {},
            )
        }
        rule.onNodeWithText("Sign in to claim and report").assertIsDisplayed()
    }

    @Test
    fun forgotPasswordScreenRendersInDarkMode() {
        val container = AppContainer(context)
        setHost(theme = ThemeSetting.DARK) {
            ForgotPasswordScreen(
                auth = container.auth,
                canPop = true,
                onPop = {},
                onHome = {},
                onDone = {},
                onToast = {},
            )
        }
        rule.onNodeWithText("Reset your password").assertIsDisplayed()
    }

    @Test
    fun notFoundScreenRendersAt360dp() {
        setHost(theme = ThemeSetting.LIGHT) {
            NotFoundScreen(onBackToBrowse = {})
        }
        rule.onNodeWithText("This page went missing").assertIsDisplayed()
    }
}
