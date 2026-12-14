package com.girish.hisaab.feature.txndetail

import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.DebitType
import com.girish.hisaab.ui.util.UiText

sealed interface TxnDetailAction {
    data object EditNote : TxnDetailAction

    data object EditFields : TxnDetailAction

    data object ChooseLink : TxnDetailAction

    data object Unlink : TxnDetailAction

    data object Delete : TxnDetailAction

    data class OpenOther(val txnId: Long) : TxnDetailAction

    data class SetDebitType(val type: DebitType) : TxnDetailAction

    data class SetCreditType(val type: CreditType) : TxnDetailAction
}

sealed interface TxnDetailEffect {
    data object Close : TxnDetailEffect

    data class Message(val text: UiText) : TxnDetailEffect
}

/** Where the detail sheet can lead. */
interface TxnDetailNavigator {
    fun editNote(txnId: Long)

    fun editFields(txnId: Long)

    fun chooseLink(creditId: Long)

    fun openOther(txnId: Long)

    fun close()
}
