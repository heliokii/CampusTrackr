package io.github.heliokii.campustrackr

import io.github.heliokii.campustrackr.data.AccountRepository
import io.github.heliokii.campustrackr.data.Claim
import io.github.heliokii.campustrackr.data.ClaimStatus
import io.github.heliokii.campustrackr.data.Dashboard
import io.github.heliokii.campustrackr.data.DemoItems
import io.github.heliokii.campustrackr.data.ItemStatus
import io.github.heliokii.campustrackr.data.SettingsStore
import io.github.heliokii.campustrackr.theme.ThemeSetting
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
class AccountAndSettingsTest {
    @Test
    fun initialsAndReturnedCount() {
        assertEquals("AR", AccountRepository.initials("Ana Reyes"))
        assertEquals("A", AccountRepository.initials("  ana  "))
        assertEquals("", AccountRepository.initials("   "))

        val resolvedItem = DemoItems.items.first().copy(status = ItemStatus.RESOLVED)
        val openItem = DemoItems.items.last().copy(status = ItemStatus.ACTIVE)
        val d = Dashboard(
            received = emptyList(),
            mine = listOf(
                Claim("c-1", openItem.id, "proof", status = ClaimStatus.APPROVED, createdAt = Instant.now(), item = resolvedItem),
                Claim("c-2", openItem.id, "proof", status = ClaimStatus.APPROVED, createdAt = Instant.now(), item = openItem),
            ),
            reports = listOf(resolvedItem, openItem),
        )
        assertEquals(2, AccountRepository.returnedCount(d))
    }

    @Test
    fun aLostReportClosedWithAReturnIsNotASecondReturn() {
        val found = DemoItems.items.first { !it.lost }.copy(status = ItemStatus.RESOLVED)
        val lost = DemoItems.items.first { it.lost }.copy(status = ItemStatus.RESOLVED)
        val owner = Dashboard(
            received = emptyList(),
            mine = listOf(Claim("c-1", found.id, "proof", status = ClaimStatus.APPROVED, createdAt = Instant.now(), item = found)),
            reports = listOf(lost),
        )
        assertEquals(1, AccountRepository.returnedCount(owner))
    }

    @Test
    fun settingsStorePersistsThemeAndSeenHome() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val store = SettingsStore(context)
        store.setThemeMode(ThemeSetting.DARK)
        store.markHomeSeen()

        val reloaded = SettingsStore(context)
        reloaded.load()
        assertEquals(ThemeSetting.DARK, reloaded.themeMode.value)
        assertTrue(reloaded.seenHome)
    }
}
