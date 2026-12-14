package com.girish.hisaab.domain.util

private val NEEDS_QUOTES = charArrayOf(',', '"', '\n', '\r')
private val FORMULA_STARTS = charArrayOf('=', '+', '-', '@')

/**
 * listOf("a", "b,c") → a,"b,c"
 *
 * Text that a spreadsheet would run as a formula ("=1+1") is prefixed with an apostrophe.
 */
fun csvRow(cells: List<String?>): String = cells.joinToString(",") { cell ->
    val text = cell.orEmpty()
    val safe = if (text.isNotEmpty() && text[0] in FORMULA_STARTS) "'$text" else text
    if (safe.indexOfAny(NEEDS_QUOTES) >= 0) "\"${safe.replace("\"", "\"\"")}\"" else safe
}
