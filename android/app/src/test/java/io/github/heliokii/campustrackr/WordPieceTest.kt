package io.github.heliokii.campustrackr

import io.github.heliokii.campustrackr.data.WordPiece
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@Serializable
private data class WordPieceFixtureCase(
    val text: String,
    val ids: List<Int>,
)

@RunWith(RobolectricTestRunner::class)
class WordPieceTest {
    private val json = Json { ignoreUnknownKeys = true }

    private fun loadVocab(): WordPiece {
        val context = RuntimeEnvironment.getApplication()
        val txt = context.assets.open("models/vocab.txt").bufferedReader().use { it.readText() }
        return WordPiece.parse(txt)
    }

    @Test
    fun matchesHuggingFaceFixtureIds() {
        val vocab = loadVocab()
        val raw = javaClass.classLoader!!.getResourceAsStream("wordpiece.json")!!.bufferedReader().use { it.readText() }
        val cases = json.decodeFromString<List<WordPieceFixtureCase>>(raw)
        assertTrue(cases.isNotEmpty())
        for (case in cases) {
            assertEquals("Mismatch for ${case.text}", case.ids, vocab.encode(case.text))
        }
    }

    @Test
    fun basicTokensLowercaseStripAccentsAndSplitPunctuation() {
        assertEquals(listOf("cafe", ",", "i", "'", "m", "65w", "!"), WordPiece.basicTokens("Café, I'm 65W!"))
        assertTrue(WordPiece.basicTokens("  \t\n ").isEmpty())
        assertEquals(listOf("中", "文"), WordPiece.basicTokens("中文"))
    }

    @Test
    fun longTextTruncatedTo256EndingWithSep() {
        val vocab = loadVocab()
        val ids = vocab.encode(List(400) { "bottle" }.joinToString(" "))
        assertEquals(256, ids.size)
        assertEquals(101, ids.first())
        assertEquals(102, ids.last())
        assertEquals(listOf(101, 102), vocab.encode(""))
    }

    @Test
    fun unknownWordsCollapseToUnk() {
        val vocab = loadVocab()
        assertEquals(listOf(101, 100, 102), vocab.encode("🧴"))
        assertEquals(listOf(101, 100, 102), vocab.encode("a".repeat(101)))
    }
}
