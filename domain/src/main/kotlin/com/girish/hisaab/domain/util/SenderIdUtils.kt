package com.girish.hisaab.domain.util

private const val PREFIX_LENGTH = 2

/** Some phones store the sender without dashes: 2 operator letters, the 6-character ID and maybe a category letter. */
private val WITHOUT_DASHES = Regex("""[A-Z]{2}([A-Z][A-Z0-9]{5})[SGPT]?""")

/** "JD-HDFCBK-S" → "HDFCBK", "AD-HDFCBK" → "HDFCBK", "JDHDFCBKS" → "HDFCBK", "+919800000000" → "+919800000000" */
fun senderCore(sender: String): String {
    val parts = sender.trim().uppercase().split('-').filter { it.isNotBlank() }
    val first = parts.firstOrNull().orEmpty()
    val hasOperatorPrefix = parts.size > 1 && first.length == PREFIX_LENGTH
    return if (hasOperatorPrefix) parts[1] else WITHOUT_DASHES.matchEntire(first)?.groupValues?.get(1) ?: first
}

/** "JD-HDFCBK-S" with {"HDFCBK"} → true */
fun isAllowlisted(sender: String, allowlist: Set<String>): Boolean {
    val core = senderCore(sender)
    return core.isNotEmpty() && allowlist.any { senderCore(it) == core }
}
