package io.github.heliokii.campustrackr

import io.github.heliokii.campustrackr.data.DemoItems
import io.github.heliokii.campustrackr.data.EMBEDDING_DIMENSIONS
import io.github.heliokii.campustrackr.data.Embedder
import io.github.heliokii.campustrackr.data.MatchKind
import io.github.heliokii.campustrackr.data.Places
import io.github.heliokii.campustrackr.data.Search
import io.github.heliokii.campustrackr.data.SemanticSearch
import io.github.heliokii.campustrackr.data.SemanticState
import io.github.heliokii.campustrackr.data.SqliteVectorStore
import io.github.heliokii.campustrackr.data.StoredVector
import io.github.heliokii.campustrackr.data.VectorStore
import io.github.heliokii.campustrackr.data.itemText
import io.github.heliokii.campustrackr.data.meanPool
import io.github.heliokii.campustrackr.ui.signature.matchReasonText
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.math.sqrt

private fun vecAt(cos: Float): FloatArray = FloatArray(EMBEDDING_DIMENSIONS).apply {
    this[0] = cos
    this[1] = sqrt(1f - cos * cos)
}

private class FakeModel : Embedder {
    val read = mutableListOf<String>()
    override suspend fun embed(text: String): FloatArray {
        read.add(text)
        return vecAt(if ("tumbler" in text) 0.36f else 0.1f)
    }
}

private class MemoryVectorStore : VectorStore {
    val rows = mutableMapOf<String, StoredVector>()
    override suspend fun load(): Map<String, StoredVector> = rows.toMap()
    override suspend fun save(id: String, text: String, vector: FloatArray) {
        rows[id] = StoredVector(text, vector)
    }
}

@RunWith(RobolectricTestRunner::class)
class SemanticTest {
    private val queryVec = vecAt(1f)
    private fun demo(name: String) = DemoItems.items.first { it.name == name }

    @Before
    fun setupPlaces() {
        Places.load(RuntimeEnvironment.getApplication())
    }

    @Test
    fun poolingAveragesTokensAndNormalizesToUnitLength() {
        val v = meanPool(floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f), tokens = 2, dim = 3)
        val half = sqrt(0.5f)
        assertEquals(half, v[0], 1e-6f)
        assertEquals(half, v[1], 1e-6f)
        assertEquals(0f, v[2], 1e-6f)
        assertEquals(0.36, Search.cosine(vecAt(0.36f), queryVec), 1e-6)
    }

    @Test
    fun itemTextAndBm25AndRrfMatchSpec() {
        assertTrue(itemText(demo("Vacuum tumbler, black")).startsWith("Vacuum tumbler, black. Matte black 500 ml tumbler"))

        val ranked = Search.rankByWords("black tumbler", DemoItems.items)
        assertEquals(demo("Vacuum tumbler, black").id, ranked.first())
        assertTrue(demo("Keys on an orange tag keychain").id !in ranked)
        assertTrue(Search.rankByWords("the of", DemoItems.items).isEmpty())

        val fused = Search.rrf(listOf(listOf("a", "b"), listOf("b", "c")))
        assertEquals(1.0 / 62 + 1.0 / 61, fused.getValue("b"), 1e-12)
        assertTrue(fused.getValue("b") > fused.getValue("a") && fused.getValue("a") > fused.getValue("c"))
    }

    @Test
    fun waterBottleFindsVacuumTumblerByMeaningAndMatchReasonsReadClearly() {
        val vectors = mapOf(
            demo("Green water bottle").id to vecAt(0.68f),
            demo("Vacuum tumbler, black").id to vecAt(0.36f),
            demo("Black backpack").id to vecAt(0.26f),
        )
        val hits = Search.searchItems(DemoItems.items, q = "water bottle", meaning = queryVec, vectors = vectors)
        assertEquals(listOf("Green water bottle", "Vacuum tumbler, black"), hits.map { it.item.name })
        assertEquals(MatchKind.WORDS, hits[0].kind)
        assertEquals(listOf("water", "bottle"), hits[0].matched)
        assertEquals(MatchKind.MEANING, hits[1].kind)
        assertTrue(hits[1].matched.isEmpty())

        assertEquals("Exact word · tumbler", matchReasonText(listOf("tumbler"), MatchKind.WORDS, "CEAFA"))
        assertEquals("Same meaning", matchReasonText(emptyList(), MatchKind.MEANING, "CEAFA"))
        assertEquals("Same building · CICS", matchReasonText(emptyList(), MatchKind.BUILDING, "CICS"))
        assertNull(matchReasonText(emptyList(), MatchKind.NONE, ""))
    }

    @Test
    fun semanticSearchCachesVectorsAndFallsBackOnFailure() = runTest {
        val store = MemoryVectorStore()
        val first = FakeModel()
        val a = SemanticSearch({ first }, { store }, { DemoItems.items })
        a.warmUp()
        assertTrue(a.ready)
        assertEquals(DemoItems.items.size, a.vectors.value.size)
        assertEquals(DemoItems.items.size, first.read.size)

        val edited = DemoItems.items.map {
            if (it.name == "Black backpack") it.copy(description = "Black backpack, now with a red keychain.") else it
        }
        val second = FakeModel()
        val b = SemanticSearch({ second }, { store }, { edited })
        b.warmUp()
        assertEquals(listOf("Black backpack. Black backpack, now with a red keychain."), second.read)
        assertNotNull(b.embedQuery("vacuum tumbler"))
        assertNull(b.embedQuery("   "))

        val broken = SemanticSearch({ error("no ONNX Runtime") }, { MemoryVectorStore() }, { DemoItems.items })
        broken.warmUp()
        assertEquals(SemanticState.UNAVAILABLE, broken.state.value)
        assertNull(broken.embedQuery("water bottle"))
        assertTrue(Search.searchItems(DemoItems.items, q = "water bottle", vectors = broken.vectors.value).isNotEmpty())
    }

    @Test
    fun sqliteVectorStorePersistsAndReloadsFloats() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val store = SqliteVectorStore(context)
        val v = vecAt(0.42f)
        store.save("item-1", "Sample text", v)
        val loaded = store.load()
        assertEquals("Sample text", loaded.getValue("item-1").text)
        assertArrayEquals(v, loaded.getValue("item-1").vector, 1e-6f)
    }
}
