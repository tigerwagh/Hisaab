package com.girish.hisaab.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import com.girish.hisaab.feature.linkoffset.LinkOffsetRoute
import com.girish.hisaab.feature.manualentry.ManualEntryMode
import com.girish.hisaab.feature.manualentry.ManualEntryRoute
import com.girish.hisaab.feature.note.NoteRoute
import com.girish.hisaab.feature.txndetail.TxnDetailNavigator
import com.girish.hisaab.feature.txndetail.TxnDetailRoute

/** Shows the top sheet of the stack. */
@Composable
fun SheetHost(stack: SheetStack) {
    val opened = stack.top ?: return
    key(opened.key) {
        when (val sheet = opened.sheet) {
            is Sheet.Note -> NoteRoute(opened.key, sheet.txnId, sheet.oneByOne, stack::pop)

            is Sheet.Detail -> TxnDetailRoute(opened.key, sheet.txnId, DetailNavigator(stack))

            is Sheet.Link -> LinkOffsetRoute(
                sheetKey = opened.key,
                creditId = sheet.creditId,
                onLinked = { needsNote ->
                    if (needsNote) stack.replaceTop(Sheet.Note(sheet.creditId)) else stack.pop()
                },
                onClose = stack::pop,
            )

            is Sheet.AddManual -> ManualEntryRoute(opened.key, ManualEntryMode.New(sheet.direction), stack::pop)

            is Sheet.EnterSms -> ManualEntryRoute(opened.key, ManualEntryMode.FromSms(sheet.smsId), stack::pop)

            is Sheet.EditTxn -> ManualEntryRoute(opened.key, ManualEntryMode.Edit(sheet.txnId), stack::pop)
        }
    }
}

private class DetailNavigator(private val stack: SheetStack) : TxnDetailNavigator {
    override fun editNote(txnId: Long) = stack.push(Sheet.Note(txnId))

    override fun editFields(txnId: Long) = stack.push(Sheet.EditTxn(txnId))

    override fun chooseLink(creditId: Long) = stack.push(Sheet.Link(creditId))

    override fun openOther(txnId: Long) = stack.push(Sheet.Detail(txnId))

    override fun close() = stack.pop()
}
