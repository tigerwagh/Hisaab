package com.girish.hisaab.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.girish.hisaab.core.constants.IntentKeys
import com.girish.hisaab.core.constants.NotificationIds
import com.girish.hisaab.di.ApplicationScope
import com.girish.hisaab.domain.handler.ChangeReason
import com.girish.hisaab.domain.handler.PromptController
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.repository.TxnRepository
import com.girish.hisaab.domain.usecase.SaveDetailsUseCase
import com.girish.hisaab.ingest.runAsync
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import javax.inject.Inject

/** Handles the reply box and the Later button, without opening the app. */
@AndroidEntryPoint
class NoteReplyReceiver : BroadcastReceiver() {
    @Inject lateinit var saveDetails: SaveDetailsUseCase

    @Inject lateinit var txns: TxnRepository

    @Inject lateinit var prompts: PromptController

    @Inject lateinit var promptNotifier: PromptNotifier

    @Inject lateinit var factory: NotificationFactory

    @Inject lateinit var poster: NotificationPoster

    @Inject @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val txnId = intent.getLongExtra(IntentKeys.EXTRA_TXN_ID, 0)
        when (intent.action) {
            IntentKeys.ACTION_LATER -> prompts.dismiss(txnId)

            IntentKeys.ACTION_REPLY -> {
                val note = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(IntentKeys.EXTRA_NOTE)
                runAsync(scope) { save(txnId, note?.toString().orEmpty()) }
            }
        }
    }

    /**
     * Credits and other note-only prompts reply here. A reply box on an expense can only come from a notification
     * posted before categories existed: its note is kept and the prompt comes back asking for the category.
     */
    private suspend fun save(txnId: Long, note: String) {
        val result = saveDetails(txnId, note, allowPartial = true, dismissPrompt = false)
        val txn = txns.get(txnId)
        when {
            txn == null -> prompts.dismiss(txnId)

            result is Outcome.Ok && !txn.needsNote -> {
                poster.post(NotificationIds.forTxn(txnId), factory.saved(txn))
                delay(SAVED_VISIBLE_MS)
                prompts.dismiss(txnId)
            }

            // Posting it again ends the "sending" spinner and keeps the question open.
            else -> promptNotifier.onTxnChanged(txn, ChangeReason.MERGED)
        }
    }

    private companion object {
        const val SAVED_VISIBLE_MS = 2_000L
    }
}
