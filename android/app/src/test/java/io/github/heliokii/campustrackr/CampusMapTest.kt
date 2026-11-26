package io.github.heliokii.campustrackr

import io.github.heliokii.campustrackr.data.CampusMapData
import io.github.heliokii.campustrackr.data.DemoItems
import io.github.heliokii.campustrackr.data.Places
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class CampusMapTest {
    @Test
    fun parsesBundledGeoJsonAndFloorSlabs() {
        val context = RuntimeEnvironment.getApplication()
        Places.load(context, force = true)
        assertEquals(17, Places.buildings.size)
        assertTrue(Places.categories.isNotEmpty())

        val campus = CampusMapData.loadCampus(context)
        assertEquals(17, campus.buildings.size)
        val bounds = campus.bounds
        assertTrue(bounds.sw.lat < bounds.ne.lat)
        assertTrue(bounds.sw.lng < bounds.ne.lng)
        assertNotNull(campus.center("cics"))

        val counts = CampusMapData.openCounts(DemoItems.items)
        assertTrue((counts["cics"]?.get(1) ?: 0) >= 1)

        // When CICS floor 2 is selected, floors > 2 are omitted and floor 2 is #FF5B1F
        val slabsJson = CampusMapData.floorSlabsGeoJson(campus, selected = "cics", floor = 2, counts = counts)
        val features = Json.parseToJsonElement(slabsJson).jsonObject["features"]!!.jsonArray
        val cicsSlabs = features.filter { it.jsonObject["properties"]!!.jsonObject["bid"]!!.jsonPrimitive.content == "cics" }
        assertEquals(2, cicsSlabs.size)
        val f2 = cicsSlabs.first { it.jsonObject["properties"]!!.jsonObject["floor"]!!.jsonPrimitive.int == 2 }
        assertEquals("#FF5B1F", f2.jsonObject["properties"]!!.jsonObject["color"]!!.jsonPrimitive.content)
        val f1 = cicsSlabs.first { it.jsonObject["properties"]!!.jsonObject["floor"]!!.jsonPrimitive.int == 1 }
        assertEquals("#FFB59A", f1.jsonObject["properties"]!!.jsonObject["color"]!!.jsonPrimitive.content)
        assertTrue(f2.jsonObject["properties"]!!.jsonObject["top"]!!.jsonPrimitive.double > f1.jsonObject["properties"]!!.jsonObject["top"]!!.jsonPrimitive.double)
    }
}
