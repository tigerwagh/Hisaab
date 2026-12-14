package com.girish.hisaab.domain.repository

import com.girish.hisaab.domain.model.IncomingSms
import com.girish.hisaab.domain.model.SmsOrigin
import java.time.Instant

/** Read-only view of the phone's SMS inbox. */
interface SmsInbox {
    fun canRead(): Boolean

    /** SMS from allowlisted senders received since [since], oldest first. */
    suspend fun read(since: Instant, allowlist: Set<String>, origin: SmsOrigin): List<IncomingSms>
}
