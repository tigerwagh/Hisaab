package com.girish.hisaab.core.constants

import com.girish.hisaab.domain.model.PeriodType

/** Channel IDs are permanent: renaming one resets the sound settings I chose for it in Android. */
object NotificationChannels {
    const val PAYMENTS = "payments"
    const val INFO = "info"
    const val LIMITS = "limits"
    const val PACE = "pace"
    const val REMINDERS = "reminders"

    const val GROUP_PROMPTS = "com.girish.hisaab.PROMPTS"
}

object NotificationIds {
    const val PROMPT_SUMMARY = 1
    const val PACE = 2
    private const val LIMIT_BASE = 10
    private const val UNREADABLE_BASE = 1_000_000_000
    private const val TXN_BASE = 1_000

    /** One slot per limit, so a breach replaces the 80% warning. Finished periods have their own slots. */
    fun forLimit(type: PeriodType, isPast: Boolean): Int =
        LIMIT_BASE + type.ordinal + if (isPast) PeriodType.entries.size else 0

    fun forTxn(txnId: Long): Int = (TXN_BASE + txnId).toInt()

    fun forSms(smsId: Long): Int = (UNREADABLE_BASE + smsId).toInt()
}
