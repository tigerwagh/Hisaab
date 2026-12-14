package com.girish.hisaab.domain.policy

/** Finds which SIM the bank's SMS arrive on. @see "SPEC FR-C7, ARCHITECTURE §10.9" */
object BankSimDetector {
    /** The most common SIM, or null when it's a tie or the phone doesn't say. */
    fun detect(subIds: List<Int?>): Int? {
        val counts = subIds.filterNotNull().groupingBy { it }.eachCount()
        val most = counts.values.maxOrNull() ?: return null
        return counts.filterValues { it == most }.keys.singleOrNull()
    }
}
