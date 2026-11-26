package io.github.heliokii.campustrackr.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

object CampusMapData {
    val MapGround = Color(0xFFEEF2F7)
    val MapRoad = Color(0xFFC9D2DE)
    val MapSelected = Color(0xFFFFB59A)
    val MapPicked = Color(0xFFFF5B1F)

    private val pastels = listOf(
        Color(0xFFC9D6E8) to Color(0xFFB7C7DE),
        Color(0xFFD7CFE6) to Color(0xFFC7BDDB),
        Color(0xFFCDE3D6) to Color(0xFFBAD6C5),
        Color(0xFFE6DACA) to Color(0xFFDACBB6),
        Color(0xFFE4CDD5) to Color(0xFFD8BAC5),
        Color(0xFFD0E1E6) to Color(0xFFBCD3DA),
    )

    private const val GAP = 0.6

    fun hex(c: Color): String = "#%06X".format(c.toArgb() and 0xFFFFFF)

    data class LatLngPoint(val lat: Double, val lng: Double)
    data class CampusBounds(val sw: LatLngPoint, val ne: LatLngPoint)

    data class Campus(
        val outline: JsonObject,
        val roads: JsonObject,
        val buildings: List<JsonObject>,
    ) {
        val bounds: CampusBounds by lazy {
            val ring = outline["geometry"]!!.jsonObject["coordinates"]!!.jsonArray.first().jsonArray
            var minLat = Double.POSITIVE_INFINITY
            var maxLat = Double.NEGATIVE_INFINITY
            var minLng = Double.POSITIVE_INFINITY
            var maxLng = Double.NEGATIVE_INFINITY
            for (pt in ring) {
                val arr = pt.jsonArray
                val lng = arr[0].jsonPrimitive.double
                val lat = arr[1].jsonPrimitive.double
                if (lat < minLat) minLat = lat
                if (lat > maxLat) maxLat = lat
                if (lng < minLng) minLng = lng
                if (lng > maxLng) maxLng = lng
            }
            CampusBounds(LatLngPoint(minLat, minLng), LatLngPoint(maxLat, maxLng))
        }

        fun center(buildingId: String): LatLngPoint? {
            val b = buildings.firstOrNull { it["properties"]?.jsonObject?.get("id")?.jsonPrimitive?.content == buildingId }
            val c = b?.get("properties")?.jsonObject?.get("center")?.jsonArray ?: return null
            return LatLngPoint(c[1].jsonPrimitive.double, c[0].jsonPrimitive.double)
        }
    }

    fun parseCampus(geojson: String): Campus {
        val features = Json.parseToJsonElement(geojson).jsonObject["features"]!!.jsonArray.map { it.jsonObject }
        fun kind(k: String) = features.filter { it["properties"]?.jsonObject?.get("kind")?.jsonPrimitive?.content == k }
        return Campus(
            outline = kind("campus").first(),
            roads = buildJsonObject {
                put("type", "FeatureCollection")
                put("features", JsonArray(kind("road")))
            },
            buildings = kind("building"),
        )
    }

    @Volatile
    private var cachedCampus: Campus? = null

    fun loadCampus(context: Context): Campus {
        cachedCampus?.let { return it }
        val geojson = context.assets.open("data/batstateu-alangilan.geojson").bufferedReader().use { it.readText() }
        return parseCampus(geojson).also { cachedCampus = it }
    }

    fun openCounts(items: Iterable<Item>): Map<String, Map<Int, Int>> {
        val out = mutableMapOf<String, MutableMap<Int, Int>>()
        for (item in items) {
            if (!item.open) continue
            val floors = out.getOrPut(item.buildingId) { mutableMapOf() }
            floors[item.floor] = (floors[item.floor] ?: 0) + 1
        }
        return out
    }

    fun totalOf(floors: Map<Int, Int>?): Int = floors?.values?.sum() ?: 0

    fun floorSlabsGeoJson(
        campus: Campus,
        selected: String? = null,
        floor: Int? = null,
        counts: Map<String, Map<Int, Int>> = emptyMap(),
    ): String {
        val most = counts.values.maxOfOrNull { totalOf(it) } ?: 0
        val features = buildJsonArray {
            campus.buildings.forEachIndexed { i, b ->
                val p = b["properties"]!!.jsonObject
                val id = p["id"]!!.jsonPrimitive.content
                val levels = p["levels"]!!.jsonPrimitive.int
                val height = p["floor_h"]!!.jsonPrimitive.double
                val (odd, even) = pastels[i % pastels.size]
                for (f in 1..levels) {
                    if (id == selected && floor != null && f > floor) continue
                    val pastel = if (f % 2 == 1) odd else even
                    val color = when {
                        id == selected -> if (f == floor) MapPicked else MapSelected
                        f == levels && most > 0 -> lerp(pastel, MapSelected, 0.7f * totalOf(counts[id]) / most)
                        else -> pastel
                    }
                    add(buildJsonObject {
                        put("type", "Feature")
                        put("id", "$id-$f")
                        put("geometry", b["geometry"]!!)
                        put("properties", buildJsonObject {
                            put("bid", id)
                            put("floor", f)
                            put("base", (f - 1) * height)
                            put("top", f * height - if (levels > 1) GAP else 0.0)
                            put("color", hex(color))
                        })
                    })
                }
            }
        }
        return buildJsonObject {
            put("type", "FeatureCollection")
            put("features", features)
        }.toString()
    }
}
