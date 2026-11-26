package io.github.heliokii.campustrackr

import io.github.heliokii.campustrackr.data.Building
import io.github.heliokii.campustrackr.data.Category
import io.github.heliokii.campustrackr.data.ClaimStatus
import io.github.heliokii.campustrackr.data.DemoItems
import io.github.heliokii.campustrackr.data.Format
import io.github.heliokii.campustrackr.data.ItemStatus
import io.github.heliokii.campustrackr.data.ItemsRepository
import io.github.heliokii.campustrackr.data.MatchKind
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.data.Search
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

class SearchAndFormatTest {
    @Before
    fun setupPlaces() {
        Places.setForTesting(
            buildings = listOf(
                Building("cics", "CICS Building", "CICS", 4, named = true),
                Building("ceafa", "CEAFA Building", "CEAFA", 5, named = true),
                Building("bldg-01", "Building 01", "", 2, named = false),
            ),
            categories = listOf(
                Category("bottles", "Bottles and lunch boxes"),
                Category("electronics", "Electronics"),
                Category("accessories", "Umbrellas and accessories"),
            ),
        )
    }

    @Test
    fun formatHelpersMatchManilaTimeAndOrdinals() {
        assertEquals("1st", Format.ordinal(1))
        assertEquals("2nd", Format.ordinal(2))
        assertEquals("3rd", Format.ordinal(3))
        assertEquals("11th", Format.ordinal(11))
        assertEquals("21st", Format.ordinal(21))

        val utc = Instant.parse("2026-11-20T07:42:00Z") // 3:42 PM UTC+8
        assertEquals("Nov 20, 3:42 PM", Format.formatWhen(utc))
        assertEquals(utc, Format.parseInstant("2026-11-20T07:42:00Z"))
        assertEquals(utc, Format.parseInstant("2026-11-20T07:42:00+00:00"))
        assertEquals(utc, Format.parseInstant("2026-11-20T15:42:00+08:00"))
        assertEquals(
            Instant.parse("2026-11-25T15:56:47.085Z"),
            Format.parseInstant("2026-11-25T15:56:47.085+00:00"),
        )
        assertEquals("CICS · 3F", Format.placeShort(Places.buildingById("cics"), 3))
        assertEquals("CICS Building, 3rd floor", Format.placeLong(Places.buildingById("cics"), 3))
    }

    @Test
    fun searchFindsTumblerAndBuildings() {
        val hits = Search.searchItems(DemoItems.items, q = "tumbler")
        assertTrue(hits.isNotEmpty())
        assertEquals("sample-01", hits.first().item.id)
        assertEquals(MatchKind.WORDS, hits.first().kind)
        assertTrue("tumbler" in hits.first().matched)

        val namedBuildings = Search.buildingsNamed("lost near cics")
        assertEquals(setOf("cics"), namedBuildings)

        val unnamedIgnored = Search.buildingsNamed("building")
        assertTrue(unnamedIgnored.isEmpty())
    }

    @Test
    fun possibleMatchesReturnsOppositeKind() {
        val bottle = DemoItems.items.first { it.id == "sample-10" } // lost green water bottle
        val matches = Search.possibleMatches(bottle, DemoItems.items)
        assertTrue(matches.all { !it.item.lost && it.item.open })
    }

    @Test
    fun statusWordAgreesWithTheReturnPath() {
        val found = DemoItems.items.first { it.id == "sample-01" }
        fun check(status: ItemStatus, claim: ClaimStatus?, step: Int, word: String) {
            assertEquals("$status/$claim", step, ItemsRepository.returnStep(status, claim))
            assertEquals("$status/$claim", word, ItemsRepository.statusText(found.copy(status = status), claim))
        }
        check(ItemStatus.ACTIVE, null, 1, "Waiting for its owner")
        check(ItemStatus.PENDING_CLAIM, ClaimStatus.PENDING, 2, "Claim pending") // claimant and finder
        check(ItemStatus.PENDING_CLAIM, null, 2, "Claim pending") // third student, who can't read the claim
        check(ItemStatus.PENDING_CLAIM, ClaimStatus.APPROVED, 3, "Claim approved")
        check(ItemStatus.ACTIVE, ClaimStatus.REJECTED, 1, "Waiting for its owner")
        check(ItemStatus.PENDING_CLAIM, ClaimStatus.REJECTED, 2, "Claim pending") // someone else claimed after a rejection
        check(ItemStatus.RESOLVED, ClaimStatus.APPROVED, 4, "Returned")
        check(ItemStatus.RESOLVED, null, 4, "Returned")

        assertEquals("Still missing", ItemsRepository.statusText(found.copy(lost = true, status = ItemStatus.ACTIVE)))
        assertEquals("Archived", ItemsRepository.statusText(found.copy(status = ItemStatus.ARCHIVED)))
    }

    @Test
    fun itemHelpersReturnExpectedStepsAndShareText() {
        assertEquals(1, ItemsRepository.returnStep(ItemStatus.ACTIVE))
        assertEquals(2, ItemsRepository.returnStep(ItemStatus.PENDING_CLAIM))
        assertEquals(3, ItemsRepository.returnStep(ItemStatus.PENDING_CLAIM, ClaimStatus.APPROVED))
        assertEquals(4, ItemsRepository.returnStep(ItemStatus.RESOLVED, ClaimStatus.APPROVED))

        val tumbler = DemoItems.items.first { it.id == "sample-01" }
        assertEquals(
            "Found: Vacuum tumbler, black, at CEAFA · 1F. Is it yours? Search for it on CampusTrackr.",
            ItemsRepository.shareText(tumbler),
        )
    }
}
