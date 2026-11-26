package io.github.heliokii.campustrackr

import io.github.heliokii.campustrackr.data.AppNotification
import io.github.heliokii.campustrackr.data.Claim
import io.github.heliokii.campustrackr.data.ClaimRow
import io.github.heliokii.campustrackr.data.ClaimStatus
import io.github.heliokii.campustrackr.data.ClaimsRepository
import io.github.heliokii.campustrackr.data.NotificationKind
import io.github.heliokii.campustrackr.data.NotificationRow
import io.github.heliokii.campustrackr.ui.screens.claimStatusWord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClaimsTest {
    @Test
    fun validateProofEnforcesLengthBounds() {
        assertTrue(ClaimsRepository.validateProof("short") != null)
        assertNull(ClaimsRepository.validateProof("Scratch on the bottom left corner"))
        assertTrue(ClaimsRepository.validateProof("x".repeat(2001)) != null)
    }

    @Test
    fun claimAndNotificationParsingPreservePrivacyText() {
        val claim = Claim.fromRow(
            ClaimRow(
                id = "c-1",
                itemId = "i-1",
                proof = "Has a blue sticker",
                status = "approved",
                createdAt = "2026-11-25T00:00:00Z",
                decidedAt = "2026-11-25T01:00:00Z",
            )
        )
        assertEquals(ClaimStatus.APPROVED, claim.status)
        assertEquals("Approved", claimStatusWord(claim.status))

        val n = AppNotification.fromRow(
            NotificationRow(
                id = "n-1",
                kind = "claim_received",
                itemId = "i-1",
                createdAt = "2026-11-25T00:00:00Z",
            )
        )
        assertEquals(NotificationKind.CLAIM_RECEIVED, n.kind)
        assertEquals("Someone claimed a report. Check their proof.", AppNotification.notificationText(n))
    }
}
