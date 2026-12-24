package ir.vandad.upgrade.ui.search

/**
 * Text normalization for search. It matches the SQL normalization used in
 * the Room queries: Arabic ي/ك become Persian ی/ک, ZWNJ (نیم‌فاصله) is removed,
 * and letters are compared without case for Latin text (SQLite LIKE does this).
 */
object SearchNormalizer {
    private const val ZWNJ = '\u200C'

    private fun normalizeChar(char: Char): Char? = when (char) {
        'ي' -> 'ی'
        'ك' -> 'ک'
        ZWNJ -> null
        else -> char.lowercaseChar()
    }

    fun normalize(input: String): String = buildString(input.length) {
        input.forEach { char ->
            normalizeChar(char)?.let { append(it) }
        }
    }.trim()

    /** Escapes LIKE wildcards so the user text is matched literally. */
    fun escapeLike(query: String): String = query
        .replace("\\", "\\\\")
        .replace("%", "\\%")
        .replace("_", "\\_")

    /**
     * Finds [rawQuery] in [text] with the same normalization and returns the
     * range in the original text, or null when it is not found.
     */
    fun highlightRange(text: String, rawQuery: String): IntRange? {
        val query = normalize(rawQuery)
        if (query.isEmpty()) return null
        val normalized = StringBuilder()
        val indexMap = ArrayList<Int>(text.length)
        text.forEachIndexed { index, char ->
            val normalizedChar = normalizeChar(char) ?: return@forEachIndexed
            normalized.append(normalizedChar)
            indexMap.add(index)
        }
        val position = normalized.indexOf(query)
        if (position < 0) return null
        val endPosition = position + query.length - 1
        if (endPosition >= indexMap.size) return null
        return indexMap[position]..indexMap[endPosition]
    }
}
