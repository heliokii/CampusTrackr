package io.github.heliokii.campustrackr.data

import java.time.Instant
import java.time.temporal.ChronoUnit

object DemoItems {
    private fun sample(
        id: String,
        type: String,
        name: String,
        categoryId: String,
        buildingId: String,
        floor: Int,
        hoursAgo: Long,
        description: String,
        status: ItemStatus = ItemStatus.ACTIVE,
    ): Item {
        val now = Instant.now()
        return Item(
            id = "sample-$id",
            lost = type == "lost",
            name = name,
            categoryId = categoryId,
            description = description,
            buildingId = buildingId,
            floor = floor,
            happenedAt = now.minus(hoursAgo + 1, ChronoUnit.HOURS),
            createdAt = now.minus(hoursAgo, ChronoUnit.HOURS),
            status = status,
        )
    }

    val items: List<Item> by lazy {
        listOf(
            sample("01", "found", "Vacuum tumbler, black", "bottles", "ceafa", 1, 2,
                "Matte black 500 ml tumbler with a small dent near the base. Left on a bench in the lobby."),
            sample("02", "found", "Blue lunch box with stickers", "bottles", "cics", 3, 5,
                "Two-layer blue lunch box. Covered in cartoon stickers."),
            sample("03", "found", "Student ID in a green lanyard", "ids-cards", "ssc", 1, 7,
                "Found near the cashier windows. The name on the card is not shown in this report."),
            sample("04", "lost", "Scientific calculator", "school-supplies", "rgr", 2, 9,
                "Gray scientific calculator with a scratched sliding cover. Last used in a 2nd floor classroom."),
            sample("05", "found", "Wireless earbuds, white case", "electronics", "gym", 1, 12,
                "White charging case, no earbuds missing. Found on the bleachers after PE class.", ItemStatus.PENDING_CLAIM),
            sample("06", "found", "Black umbrella with wooden handle", "accessories", "cics", 1, 20,
                "Folding umbrella, wooden hook handle. Left in the umbrella stand by the entrance."),
            sample("07", "lost", "Laptop charger, USB-C", "electronics", "cics", 4, 26,
                "White 65 W USB-C charger with a frayed cable near the plug."),
            sample("08", "found", "Keys on an orange tag keychain", "keys", "ceafa", 3, 30,
                "Three keys on a ring with a small orange tag keychain."),
            sample("09", "lost", "Engineering notebook, yellow cover", "books-notes", "ceafa", 2, 40,
                "Yellow spiral notebook with circuit diagrams. Name written inside the cover."),
            sample("10", "lost", "Green water bottle", "bottles", "bldg-01", 2, 52,
                "Green insulated bottle with a carry loop and a university sticker."),
            sample("11", "found", "Eyeglasses in a brown case", "accessories", "ssc", 2, 60,
                "Black frames in a brown hard case. Found near the registrar windows."),
            sample("12", "lost", "Black backpack", "bags", "gym", 1, 75,
                "Black backpack with a gray side pocket and a broken zipper pull."),
            sample("13", "found", "Brown leather wallet", "wallets", "rgr", 1, 90,
                "Brown bifold wallet. Handed to the guard desk; cards inside are kept private."),
        )
    }
}
