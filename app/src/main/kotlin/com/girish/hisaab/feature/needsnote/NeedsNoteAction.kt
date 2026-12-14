package com.girish.hisaab.feature.needsnote

sealed interface NeedsNoteAction {
    data object GoBack : NeedsNoteAction

    data class WriteNote(val txnId: Long) : NeedsNoteAction

    data class EnterSms(val smsId: Long) : NeedsNoteAction
}

/** Where the list can lead. */
interface NeedsNoteNavigator {
    fun goBack()

    fun writeNote(txnId: Long)

    fun enterSms(smsId: Long)
}
