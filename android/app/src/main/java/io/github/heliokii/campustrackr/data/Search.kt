package io.github.heliokii.campustrackr.data

import kotlin.math.ln
import kotlin.math.max

enum class MatchKind { NONE, WORDS, MEANING, BUILDING }

data class Hit(
    val item: Item,
    val matched: List<String> = emptyList(),
    val kind: MatchKind = MatchKind.NONE,
)

data class KeywordHit(
    val item: Item,
    val matched: List<String>,
    val score: Double,
)

object Search {
    const val MEANING_THRESHOLD = 0.28

    private val stopwords = setOf(
        "a", "an", "and", "are", "at", "be", "by", "for", "from", "has", "have", "i", "in", "is", "it", "its", "my",
        "near", "of", "on", "or", "our", "the", "this", "that", "to", "was", "were", "with", "lost", "found", "left",
        "forgot", "forgotten", "someone", "somewhere", "yesterday", "today", "please", "help", "item", "thing",
        "color", "colour",
    )

    private val accents = mapOf(
        'à' to 'a', 'á' to 'a', 'â' to 'a', 'ã' to 'a', 'ä' to 'a', 'å' to 'a', 'ç' to 'c',
        'è' to 'e', 'é' to 'e', 'ê' to 'e', 'ë' to 'e', 'ì' to 'i', 'í' to 'i', 'î' to 'i', 'ï' to 'i',
        'ñ' to 'n', 'ò' to 'o', 'ó' to 'o', 'ô' to 'o', 'õ' to 'o', 'ö' to 'o',
        'ù' to 'u', 'ú' to 'u', 'û' to 'u', 'ü' to 'u', 'ý' to 'y', 'ÿ' to 'y',
    )

    private val combiningMarks = Regex("[\u0300-\u036F]")
    private val splitRegex = Regex("[^a-z0-9]+")
    private val ssesRegex = Regex("(ss|x|ch|sh)es$")
    private val iesRegex = Regex("[^aeiou]ies$")
    private val singleSRegex = Regex("[^su]s$")

    private fun plain(text: String): List<String> {
        val folded = buildString(text.length) {
            for (ch in text.lowercase()) {
                append(accents[ch] ?: ch)
            }
        }.replace(combiningMarks, "")
        return folded.split(splitRegex).filter { it.isNotEmpty() && it !in stopwords }
    }

    private fun words(text: String): List<String> = plain(text).distinct()

    // shortcut: English plurals only; add a real stemmer if Filipino search lands
    private fun fold(w: String): String {
        if (w.length < 4) return w
        if (ssesRegex.containsMatchIn(w)) return w.dropLast(2)
        if (iesRegex.containsMatchIn(w)) return w.dropLast(3) + "y"
        if (singleSRegex.containsMatchIn(w) && !w.endsWith("is")) return w.dropLast(1)
        return w
    }

    fun tokenize(text: String): List<String> = words(text).map(::fold).distinct()

    fun matchWords(query: String, text: String): List<String> {
        val have = tokenize(text).toSet()
        return words(query).filter { fold(it) in have }
    }

    private fun textOf(it: Item): String = "${it.name} ${it.description}"

    fun findKeywordMatches(query: String, items: List<Item>): List<KeywordHit> {
        val wanted = tokenize(query)
        if (wanted.isEmpty()) return emptyList()
        val hits = items.mapIndexedNotNull { index, item ->
            val matched = matchWords(query, textOf(item))
            if (matched.isEmpty()) null else Triple(index, item, matched)
        }
        return hits.sortedWith(
            compareByDescending<Triple<Int, Item, List<String>>> { it.third.size.toDouble() / wanted.size }
                .thenBy { it.first }
        ).map { (_, item, matched) ->
            KeywordHit(item, matched, matched.size.toDouble() / wanted.size)
        }
    }

    fun rankByWords(query: String, items: List<Item>): List<String> {
        val wanted = tokenize(query)
        if (wanted.isEmpty() || items.isEmpty()) return emptyList()
        val docs = items.map { plain(textOf(it)).map(::fold) }
        val average = docs.sumOf { it.size }.toDouble() / docs.size
        val withWord = wanted.associateWith { w -> docs.count { w in it } }
        val scored = mutableListOf<Pair<Int, Double>>()
        for ((i, doc) in docs.withIndex()) {
            var score = 0.0
            for (w in wanted) {
                val tf = doc.count { it == w }
                if (tf == 0) continue
                val n = withWord.getValue(w)
                val idf = ln(1.0 + (docs.size - n + 0.5) / (n + 0.5))
                score += idf * tf * 2.2 / (tf + 1.2 * (0.25 + 0.75 * doc.size / max(average, 1.0)))
            }
            if (score > 0.0) scored.add(i to score)
        }
        return scored.sortedWith(compareByDescending<Pair<Int, Double>> { it.second }.thenBy { it.first })
            .map { items[it.first].id }
    }

    fun cosine(a: FloatArray, b: FloatArray): Double {
        var s = 0.0
        for (i in a.indices) {
            s += a[i] * b[i]
        }
        return s
    }

    fun rankByMeaning(query: FloatArray, vectors: Map<String, FloatArray>, ids: Iterable<String>): List<String> {
        return ids.mapNotNull { id ->
            val v = vectors[id] ?: return@mapNotNull null
            val s = cosine(query, v)
            if (s >= MEANING_THRESHOLD) id to s else null
        }.sortedByDescending { it.second }.map { it.first }
    }

    fun buildingsNamed(query: String): Set<String> {
        val qWords = words(query)
        val spaced = " ${qWords.joinToString(" ")} "
        return Places.buildings.mapNotNull { b ->
            val abbrMatch = b.abbr.isNotEmpty() && b.abbr.lowercase() in qWords
            val nameMatch = b.named && spaced.contains(" ${words(b.name).joinToString(" ")} ")
            if (abbrMatch || nameMatch) b.id else null
        }.toSet()
    }

    fun rrf(rankings: List<List<String>>, k: Int = 60): Map<String, Double> {
        val out = mutableMapOf<String, Double>()
        for (ranking in rankings) {
            ranking.forEachIndexed { rank, id ->
                out[id] = (out[id] ?: 0.0) + 1.0 / (k + rank + 1)
            }
        }
        return out
    }

    fun searchItems(
        items: List<Item>,
        q: String = "",
        lost: Boolean? = null,
        category: String? = null,
        building: String? = null,
        floor: Int? = null,
        meaning: FloatArray? = null,
        vectors: Map<String, FloatArray> = emptyMap(),
    ): List<Hit> {
        val pool = items.filter { it ->
            (lost == null || it.lost == lost) &&
                (category == null || it.categoryId == category) &&
                (building == null || it.buildingId == building) &&
                (floor == null || it.floor == floor)
        }.sortedByDescending { it.createdAt }

        if (q.isBlank()) return pool.map { Hit(item = it) }

        val byMeaning = if (meaning == null) emptyList() else rankByMeaning(meaning, vectors, pool.map { it.id })
        val named = buildingsNamed(q)
        val byPlace = pool.filter { it.buildingId in named }.map { it.id }
        val fused = rrf(listOf(rankByWords(q, pool), byMeaning, byPlace))
        val order = pool.mapIndexed { i, it -> it.id to i }.toMap()
        val ids = fused.keys.sortedWith(
            compareByDescending<String> { fused[it] ?: 0.0 }.thenBy { order[it] ?: Int.MAX_VALUE }
        )
        val byId = pool.associateBy { it.id }
        val meant = byMeaning.toSet()

        return ids.mapNotNull { id ->
            val item = byId[id] ?: return@mapNotNull null
            val matched = matchWords(q, textOf(item))
            val kind = when {
                matched.isNotEmpty() -> MatchKind.WORDS
                id in meant -> MatchKind.MEANING
                else -> MatchKind.BUILDING
            }
            Hit(item = item, matched = matched, kind = kind)
        }
    }

    fun possibleMatches(item: Item, pool: List<Item>): List<Hit> {
        val others = pool.filter { it.id != item.id && it.lost != item.lost && it.open }
        return findKeywordMatches(textOf(item), others)
            .withIndex()
            .sortedWith(
                compareByDescending<IndexedValue<KeywordHit>> { if (it.value.item.categoryId == item.categoryId) 1 else 0 }
                    .thenBy { it.index }
            )
            .take(3)
            .map { Hit(item = it.value.item, matched = it.value.matched, kind = MatchKind.WORDS) }
    }
}
