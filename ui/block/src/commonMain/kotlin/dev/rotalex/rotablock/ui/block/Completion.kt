package dev.rotalex.rotablock.ui.block

/**
 * The completion candidates [symbols] offers while [prefix] is being typed.
 *
 * Names starting with the prefix come first in document order, then names merely containing it;
 * the name that already equals the typed text is not offered back. Matching ignores case, and at
 * most [limit] candidates are returned.
 */
internal fun completionSuggestions(symbols: List<String>, prefix: String, limit: Int = 8): List<String> {
    if (limit <= 0) return emptyList()
    val needle = prefix.trim()
    val prefixMatches = symbols.filter { candidate ->
        candidate != needle && candidate.startsWith(needle, ignoreCase = true)
    }
    if (needle.isEmpty()) return prefixMatches.take(limit)
    val seen = prefixMatches.toSet()
    val substringMatches = symbols.filter { candidate ->
        candidate != needle && candidate !in seen && candidate.contains(needle, ignoreCase = true)
    }
    return (prefixMatches + substringMatches).take(limit)
}
