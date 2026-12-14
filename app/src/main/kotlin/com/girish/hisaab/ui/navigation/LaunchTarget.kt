package com.girish.hisaab.ui.navigation

import android.content.Context
import android.content.Intent
import com.girish.hisaab.MainActivity
import com.girish.hisaab.core.constants.IntentKeys

/** Where a notification tap leads. */
sealed interface LaunchTarget {
    /** Stored in the intent. Not the class name, which R8 shortens in release builds. */
    private val key: String
        get() = when (this) {
            Home -> HOME
            NeedsNote -> NEEDS_NOTE
            is Note -> NOTE
            is Detail -> DETAIL
            is Link -> LINK
            is Unreadable -> UNREADABLE
        }

    data object Home : LaunchTarget

    data object NeedsNote : LaunchTarget

    data class Note(val txnId: Long) : LaunchTarget

    data class Detail(val txnId: Long) : LaunchTarget

    data class Link(val creditId: Long) : LaunchTarget

    data class Unreadable(val smsId: Long) : LaunchTarget

    fun toIntent(context: Context): Intent {
        val intent = Intent(context, MainActivity::class.java)
            .putExtra(IntentKeys.EXTRA_TARGET, key)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return when (this) {
            Home, NeedsNote -> intent
            is Note -> intent.putExtra(IntentKeys.EXTRA_TXN_ID, txnId)
            is Detail -> intent.putExtra(IntentKeys.EXTRA_TXN_ID, txnId)
            is Link -> intent.putExtra(IntentKeys.EXTRA_TXN_ID, creditId)
            is Unreadable -> intent.putExtra(IntentKeys.EXTRA_SMS_ID, smsId)
        }
    }

    companion object {
        private const val HOME = "home"
        private const val NEEDS_NOTE = "needs_note"
        private const val NOTE = "note"
        private const val DETAIL = "detail"
        private const val LINK = "link"
        private const val UNREADABLE = "unreadable"

        fun from(intent: Intent): LaunchTarget? {
            val txnId = intent.getLongExtra(IntentKeys.EXTRA_TXN_ID, 0)
            return when (intent.getStringExtra(IntentKeys.EXTRA_TARGET)) {
                HOME -> Home
                NEEDS_NOTE -> NeedsNote
                NOTE -> Note(txnId)
                DETAIL -> Detail(txnId)
                LINK -> Link(txnId)
                UNREADABLE -> Unreadable(intent.getLongExtra(IntentKeys.EXTRA_SMS_ID, 0))
                else -> null
            }
        }
    }
}
