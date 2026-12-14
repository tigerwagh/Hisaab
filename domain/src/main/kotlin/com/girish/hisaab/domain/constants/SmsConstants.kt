package com.girish.hisaab.domain.constants

import java.time.Duration

object SmsConstants {
    /**
     * HDFC's usual sender is HDFCBK. HDFCK is also accepted because it's what the owner reported,
     * and the exact text is still to be confirmed (OPEN-QUESTIONS P1).
     */
    val DEFAULT_ALLOWLIST: Set<String> = setOf("HDFCBK", "HDFCK")
    const val DEFAULT_RETENTION_DAYS = 180
    const val HISTORY_DAYS = 90L
    val RECONCILE_WINDOW: Duration = Duration.ofHours(24)

    /** An SMS this fresh is still on its way through the live receiver, so it hasn't been missed. */
    val LIVE_GRACE: Duration = Duration.ofSeconds(10)

    /**
     * The inbox and the SMS broadcast can report slightly different times for one message.
     * The same text from the same sender within this window is the same SMS (SPEC S6: zero duplicates).
     */
    val DUPLICATE_WINDOW: Duration = Duration.ofMinutes(10)
}
