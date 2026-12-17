package dev.neoworks.pathways.core.search

/**
 * Turns what the user typed into an FTS5 `MATCH` expression, or null when there is nothing to search for.
 *
 * Every word becomes a quoted phrase, so punctuation and FTS operators (`-`, `OR`, `:`) are
 * searched for as text instead of being interpreted. The last word also matches as a prefix,
 * because the user is probably still typing it. The index's tokenizer lowercases and strips
 * diacritics on both sides, so "Köln" and "koln" find each other.
 */
internal fun ftsQuery(text: String): String? {
    val words = text.split(WHITESPACE).filter { word -> word.any(Char::isLetterOrDigit) }
    if (words.isEmpty()) return null
    return words.mapIndexed { index, word ->
        val phrase = "\"${word.replace("\"", "\"\"")}\""
        if (index == words.lastIndex) "$phrase*" else phrase
    }.joinToString(" ")
}

private val WHITESPACE = Regex("\\s+")
