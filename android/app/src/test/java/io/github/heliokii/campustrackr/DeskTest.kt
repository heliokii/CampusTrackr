package io.github.heliokii.campustrackr

import io.github.heliokii.campustrackr.data.ClaimRow
import io.github.heliokii.campustrackr.data.DeskItem
import io.github.heliokii.campustrackr.data.DeskItemNested
import io.github.heliokii.campustrackr.data.DeskItemRow
import io.github.heliokii.campustrackr.data.DeskRepository
import io.github.heliokii.campustrackr.data.DeskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeskTest {
    @Test
    fun validateShelfChecksBlankAndMaxLength() {
        assertTrue(DeskRepository.validateShelf("   ") != null)
        assertTrue(DeskRepository.validateShelf("x".repeat(41)) != null)
        assertNull(DeskRepository.validateShelf("B-04"))
    }

    @Test
    fun deskItemStatusFollowsReleaseAndApprovedClaim() {
        fun makeEntry(claimStatus: String? = null, releasedAt: String? = null, releasedBy: String? = null): DeskItem {
            val claims = if (claimStatus == null) emptyList() else listOf(
                ClaimRow(
                    id = "c-1",
                    itemId = "i-1",
                    proof = "Detail on bottom",
                    status = claimStatus,
                    createdAt = "2026-11-25T00:05:00Z",
                )
            )
            return DeskItem.fromRow(
                DeskItemRow(
                    shelf = "B-04",
                    loggedAt = "2026-11-25T00:00:00Z",
                    releasedAt = releasedAt,
                    releasedBy = releasedBy,
                    items = DeskItemNested(
                        id = "i-1",
                        reportType = "found",
                        itemName = "Umbrella",
                        categoryId = "accessories",
                        buildingId = "cics",
                        floor = 1,
                        happenedAt = "2026-11-25T00:00:00Z",
                        status = "active",
                        createdAt = "2026-11-25T00:00:00Z",
                        claims = claims,
                    ),
                ),
                me = "staff-1",
            )
        }

        assertEquals(DeskStatus.ON_SHELF, makeEntry(claimStatus = "pending").status)
        assertEquals(DeskStatus.TO_RELEASE, makeEntry(claimStatus = "approved").status)
        val released = makeEntry(claimStatus = "approved", releasedAt = "2026-11-25T01:00:00Z", releasedBy = "staff-1")
        assertEquals(DeskStatus.RELEASED, released.status)
        assertTrue(released.releasedByMe)
    }
}
