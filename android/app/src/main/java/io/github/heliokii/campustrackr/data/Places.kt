package io.github.heliokii.campustrackr.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class Building(
    val id: String,
    val name: String,
    val abbr: String,
    val levels: Int,
    /** False while the campus hasn't confirmed the name ("Building 07"). */
    val named: Boolean,
) {
    /** "CICS Building (CICS)" in lists; buildings without an abbreviation show the name alone. */
    val label: String get() = if (abbr.isEmpty()) name else "$name ($abbr)"
}

@Serializable
data class Category(
    val id: String,
    val label: String,
)

object Places {
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    var buildings: List<Building> = emptyList()
        private set

    @Volatile
    var categories: List<Category> = emptyList()
        private set

    fun parseBuildings(geojson: String): List<Building> {
        val features = json.parseToJsonElement(geojson).jsonObject["features"]?.jsonArray ?: return emptyList()
        return features.mapNotNull { el ->
            val props = el.jsonObject["properties"]?.jsonObject ?: return@mapNotNull null
            if (props["kind"]?.jsonPrimitive?.content != "building") return@mapNotNull null
            val id = props["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
            val rawName = props["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
            val abbr = props["abbr"]?.jsonPrimitive?.content ?: ""
            val levels = props["levels"]?.jsonPrimitive?.intOrNull ?: 1
            val named = props["name_verified"]?.jsonPrimitive?.booleanOrNull == true
            Building(
                id = id,
                name = rawName.replace(" (name needed)", ""),
                abbr = abbr,
                levels = levels,
                named = named,
            )
        }.sortedWith(compareBy<Building> { !it.named }.thenBy { it.name.lowercase() })
    }

    fun parseCategories(raw: String): List<Category> = json.decodeFromString(raw)

    fun load(context: Context, force: Boolean = false) {
        if (!force && buildings.isNotEmpty() && categories.isNotEmpty()) return
        val geo = context.assets.open("data/batstateu-alangilan.geojson").bufferedReader().use { it.readText() }
        val cats = context.assets.open("data/categories.json").bufferedReader().use { it.readText() }
        buildings = parseBuildings(geo)
        categories = parseCategories(cats)
    }

    /** For unit tests without an Android Context. */
    fun setForTesting(buildings: List<Building>, categories: List<Category>) {
        this.buildings = buildings
        this.categories = categories
    }

    fun buildingById(id: String?): Building? = id?.let { target -> buildings.firstOrNull { it.id == target } }

    fun categoryLabel(id: String?): String =
        id?.let { target -> categories.firstOrNull { it.id == target }?.label } ?: "Other"
}
