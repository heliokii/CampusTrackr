package io.github.heliokii.campustrackr.data

/**
 * BERT's WordPiece tokenizer for all-MiniLM-L6-v2 (uncased) in Kotlin.
 * Gives the exact token IDs Hugging Face's BertWordPieceTokenizer produces.
 */
class WordPiece(vocab: List<String>) {
    private val ids: Map<String, Int> = buildMap(vocab.size) {
        vocab.forEachIndexed { index, token -> put(token, index) }
    }
    private val cls: Int = ids.getValue("[CLS]")
    private val sep: Int = ids.getValue("[SEP]")
    private val unk: Int = ids.getValue("[UNK]")

    fun encode(text: String, maxLength: Int = 256): List<Int> {
        val out = mutableListOf(cls)
        for (word in basicTokens(text)) {
            out.addAll(pieces(word))
            if (out.size >= maxLength - 1) break
        }
        return out.take(maxLength - 1) + sep
    }

    private fun pieces(word: String): List<Int> {
        val codePoints = word.codePoints().toArray()
        if (codePoints.size > 100) return listOf(unk)
        val out = mutableListOf<Int>()
        var start = 0
        while (start < codePoints.size) {
            var id: Int? = null
            var end = codePoints.size
            while (end > start) {
                val piece = String(codePoints, start, end - start)
                id = ids[if (start == 0) piece else "##$piece"]
                if (id != null) break
                end--
            }
            if (id == null) return listOf(unk)
            out.add(id)
            start = end
        }
        return out
    }

    companion object {
        fun parse(vocabTxt: String): WordPiece = WordPiece(vocabTxt.lines())

        fun basicTokens(text: String): List<String> {
            val clean = StringBuilder()
            val iter = text.codePoints().iterator()
            while (iter.hasNext()) {
                val r = iter.nextInt()
                if (r == 0 || r == 0xFFFD || isControl(r)) continue
                when {
                    isWhitespace(r) -> clean.append(' ')
                    isCjk(r) -> {
                        clean.append(' ')
                        clean.appendCodePoint(r)
                        clean.append(' ')
                    }
                    else -> clean.appendCodePoint(r)
                }
            }
            val out = mutableListOf<String>()
            for (raw in clean.toString().split(' ')) {
                if (raw.isEmpty()) continue
                val stripped = stripAccents(raw.lowercase())
                var word = StringBuilder()
                val cpIter = stripped.codePoints().iterator()
                while (cpIter.hasNext()) {
                    val r = cpIter.nextInt()
                    if (isPunctuation(r)) {
                        if (word.isNotEmpty()) {
                            out.add(word.toString())
                            word = StringBuilder()
                        }
                        out.add(String(Character.toChars(r)))
                    } else {
                        word.appendCodePoint(r)
                    }
                }
                if (word.isNotEmpty()) out.add(word.toString())
            }
            return out
        }

        private val accents = mapOf(
            'à' to 'a', 'á' to 'a', 'â' to 'a', 'ã' to 'a', 'ä' to 'a', 'å' to 'a', 'ā' to 'a', 'ă' to 'a', 'ą' to 'a',
            'ç' to 'c', 'ć' to 'c', 'ĉ' to 'c', 'ċ' to 'c', 'č' to 'c', 'ď' to 'd',
            'è' to 'e', 'é' to 'e', 'ê' to 'e', 'ë' to 'e', 'ē' to 'e', 'ĕ' to 'e', 'ė' to 'e', 'ę' to 'e', 'ě' to 'e',
            'ĝ' to 'g', 'ğ' to 'g', 'ġ' to 'g', 'ģ' to 'g', 'ĥ' to 'h',
            'ì' to 'i', 'í' to 'i', 'î' to 'i', 'ï' to 'i', 'ĩ' to 'i', 'ī' to 'i', 'ĭ' to 'i', 'į' to 'i',
            'ĵ' to 'j', 'ķ' to 'k', 'ĺ' to 'l', 'ļ' to 'l', 'ľ' to 'l',
            'ñ' to 'n', 'ń' to 'n', 'ņ' to 'n', 'ň' to 'n',
            'ò' to 'o', 'ó' to 'o', 'ô' to 'o', 'õ' to 'o', 'ö' to 'o', 'ō' to 'o', 'ŏ' to 'o', 'ő' to 'o',
            'ŕ' to 'r', 'ŗ' to 'r', 'ř' to 'r',
            'ś' to 's', 'ŝ' to 's', 'ş' to 's', 'š' to 's', 'ţ' to 't', 'ť' to 't',
            'ù' to 'u', 'ú' to 'u', 'û' to 'u', 'ü' to 'u', 'ũ' to 'u', 'ū' to 'u', 'ŭ' to 'u', 'ů' to 'u', 'ű' to 'u', 'ų' to 'u',
            'ŵ' to 'w', 'ý' to 'y', 'ÿ' to 'y', 'ŷ' to 'y',
            'ź' to 'z', 'ż' to 'z', 'ž' to 'z',
        )

        private fun stripAccents(word: String): String {
            val out = StringBuilder()
            val iter = word.codePoints().iterator()
            while (iter.hasNext()) {
                val r = iter.nextInt()
                if (r in 0x300..0x36F) continue
                if (r <= 0xFFFF) {
                    val ch = r.toChar()
                    out.append(accents[ch] ?: ch)
                } else {
                    out.appendCodePoint(r)
                }
            }
            return out.toString()
        }

        private fun isWhitespace(r: Int): Boolean =
            r == 0x20 || r == 0x09 || r == 0x0A || r == 0x0D || r == 0xA0 || r == 0x1680 ||
                (r in 0x2000..0x200A) || r == 0x202F || r == 0x205F || r == 0x3000

        private fun isControl(r: Int): Boolean =
            (r < 0x20 && r != 0x09 && r != 0x0A && r != 0x0D) || (r in 0x7F..0x9F) || r == 0xAD ||
                (r in 0x200B..0x200F) || (r in 0x202A..0x202E) || (r in 0x2060..0x2064) || r == 0xFEFF

        private val extraPunctuation = setOf(0xA1, 0xA7, 0xAB, 0xB6, 0xB7, 0xBB, 0xBF)

        private fun isPunctuation(r: Int): Boolean =
            (r in 33..47) || (r in 58..64) || (r in 91..96) || (r in 123..126) ||
                r in extraPunctuation || (r in 0x2010..0x2027) ||
                (r in 0x2030..0x205E) || (r in 0x3001..0x3003) || (r in 0x3008..0x3011) ||
                (r in 0x3014..0x301F) || (r in 0xFF01..0xFF0F) || (r in 0xFF1A..0xFF20)

        private fun isCjk(r: Int): Boolean =
            (r in 0x4E00..0x9FFF) || (r in 0x3400..0x4DBF) || (r in 0x20000..0x2A6DF) ||
                (r in 0x2A700..0x2CEAF) || (r in 0xF900..0xFAFF) || (r in 0x2F800..0x2FA1F)
    }
}
