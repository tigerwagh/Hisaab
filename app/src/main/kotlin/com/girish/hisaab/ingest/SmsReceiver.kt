package com.girish.hisaab.ingest

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.girish.hisaab.core.util.smsSubscriptionId
import com.girish.hisaab.di.ApplicationScope
import com.girish.hisaab.domain.model.IncomingSms
import com.girish.hisaab.domain.model.SmsOrigin
import com.girish.hisaab.domain.time.AppClock
import com.girish.hisaab.domain.usecase.IngestSmsUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import timber.log.Timber
import java.time.Instant
import javax.inject.Inject

/** Wakes up for every SMS and hands it to [IngestSmsUseCase], which drops anything that isn't from the bank. */
@AndroidEntryPoint
class SmsReceiver : BroadcastReceiver() {
    @Inject lateinit var ingest: IngestSmsUseCase

    @Inject lateinit var clock: AppClock

    @Inject @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = read(intent)
        runAsync(scope) {
            messages.forEach { Timber.d("SMS handled: %s", ingest(it)) }
        }
    }

    /** A long SMS arrives in parts from one sender: they're joined in order (SPEC FR-C2). */
    private fun read(intent: Intent): List<IncomingSms> {
        val subId = intent.smsSubscriptionId()
        return Telephony.Sms.Intents.getMessagesFromIntent(intent).orEmpty().filterNotNull()
            .groupBy { it.displayOriginatingAddress.orEmpty() }
            .map { (sender, parts) ->
                IncomingSms(
                    sender = sender,
                    body = parts.joinToString("") { it.displayMessageBody.orEmpty() },
                    smscAt = Instant.ofEpochMilli(parts.first().timestampMillis),
                    receivedAt = clock.now(),
                    subId = subId,
                    origin = SmsOrigin.LIVE,
                )
            }
    }
}
