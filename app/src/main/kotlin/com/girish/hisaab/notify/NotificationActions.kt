package com.girish.hisaab.notify

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.girish.hisaab.R
import com.girish.hisaab.core.constants.IntentKeys
import com.girish.hisaab.core.constants.NotificationIds
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** The buttons under a prompt. */
class NotificationActions @Inject constructor(@param:ApplicationContext private val context: Context) {
    /** The reply box, with my quick notes above the keyboard (SPEC FR-N5). */
    fun reply(txnId: Long, quickNotes: List<String>): NotificationCompat.Action {
        val input = RemoteInput.Builder(IntentKeys.EXTRA_NOTE)
            .setLabel(context.getString(R.string.notify_reply_hint))
            .setChoices(quickNotes.toTypedArray<CharSequence>())
            .build()
        // Android writes my reply into this intent, so it has to be mutable.
        val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val intent = broadcast(IntentKeys.ACTION_REPLY, txnId, mutable)
        return NotificationCompat.Action.Builder(R.drawable.ic_edit_note, context.getString(R.string.add_note), intent)
            .addRemoteInput(input)
            .setAllowGeneratedReplies(false)
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
            .build()
    }

    fun later(txnId: Long): NotificationCompat.Action = NotificationCompat.Action(
        0,
        context.getString(R.string.notify_later),
        broadcast(IntentKeys.ACTION_LATER, txnId, PendingIntent.FLAG_IMMUTABLE),
    )

    private fun broadcast(action: String, txnId: Long, mutability: Int): PendingIntent = PendingIntent.getBroadcast(
        context,
        NotificationIds.forTxn(txnId),
        Intent(context, NoteReplyReceiver::class.java).setAction(action).putExtra(IntentKeys.EXTRA_TXN_ID, txnId),
        PendingIntent.FLAG_UPDATE_CURRENT or mutability,
    )
}
