package io.github.petrf22.vernostnikarta.util

import java.text.Normalizer
import java.util.Locale

private val COMBINING_MARKS = Regex("\\p{Mn}+")

/**
 * Lower-cases the text and strips diacritics, so that "zabka" matches "Žabka".
 * Letters that do not decompose in Unicode (ł, ß, ø, đ) are mapped by hand.
 */
fun normalizeForSearch(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(COMBINING_MARKS, "")
        .lowercase(Locale.ROOT)
        .replace('ł', 'l')
        .replace('ø', 'o')
        .replace('đ', 'd')
        .replace("ß", "ss")
        .trim()

/**
 * How well [text] matches [query], both already normalized: 0 = starts with it, 1 = one of its words
 * starts with it, 2 = contains it, null = no match.
 */
fun matchRank(text: String, query: String): Int? = when {
    text.startsWith(query) -> 0
    text.split(' ', '-', '.', '&', '/').any { it.startsWith(query) } -> 1
    text.contains(query) -> 2
    else -> null
}
