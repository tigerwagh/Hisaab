package com.girish.hisaab.domain.util

private val WHITESPACE = Regex("""\s+""")
private val NOT_WORD = Regex("""[^\p{L}\p{N} ]+""")

/** "  Rahul   S " → "Rahul S" */
fun collapseSpaces(text: String): String = text.replace(WHITESPACE, " ").trim()

/** "Swiggy Ltd." → "SWIGGY LTD", for comparing payees */
fun normalisePayee(name: String): String = collapseSpaces(name.uppercase().replace(NOT_WORD, " "))

/** " Rahul@OKHDFC " → "rahul@okhdfc" */
fun normaliseVpa(vpa: String): String = vpa.trim().lowercase()

/** ".SWIGGY, " → "SWIGGY"; blank → null */
fun cleanPayee(raw: String): String? = collapseSpaces(raw).trim(' ', '.', ',', ';', ':', '-').ifEmpty { null }
