package com.girish.hisaab.ingest

import android.content.Context
import com.girish.hisaab.core.permission.AppPermissions
import com.girish.hisaab.core.util.readInbox
import com.girish.hisaab.di.IoDispatcher
import com.girish.hisaab.domain.model.IncomingSms
import com.girish.hisaab.domain.model.SmsOrigin
import com.girish.hisaab.domain.repository.SmsInbox
import com.girish.hisaab.domain.util.isAllowlisted
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.time.Instant
import javax.inject.Inject

class AndroidSmsInbox @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val io: CoroutineDispatcher,
) : SmsInbox {
    override fun canRead(): Boolean = AppPermissions.hasSms(context)

    override suspend fun read(since: Instant, allowlist: Set<String>, origin: SmsOrigin): List<IncomingSms> =
        withContext(io) {
            context.contentResolver.readInbox(since) { isAllowlisted(it, allowlist) }.map {
                IncomingSms(it.sender, it.body, it.sentAt, it.receivedAt, it.subId, origin)
            }
        }
}
