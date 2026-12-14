package com.girish.hisaab.core.util

import android.content.ContentResolver
import android.database.Cursor
import android.provider.Telephony
import java.time.Instant

data class InboxRow(
    val sender: String,
    val body: String,
    val sentAt: Instant,
    val receivedAt: Instant,
    val subId: Int?,
)

/** Column names different brands use for the SIM, most common first. */
private val SIM_COLUMNS = listOf(Telephony.Sms.SUBSCRIPTION_ID, "sim_id", "sim_slot")

/** Reads the SMS inbox from [since], oldest first. Only rows whose sender passes [isWanted] are kept. */
fun ContentResolver.readInbox(since: Instant, isWanted: (String) -> Boolean): List<InboxRow> {
    // A null projection returns every column, so a brand-specific SIM column can't break the query.
    val cursor = query(
        Telephony.Sms.Inbox.CONTENT_URI,
        null,
        "${Telephony.Sms.DATE} >= ?",
        arrayOf(since.toEpochMilli().toString()),
        "${Telephony.Sms.DATE} ASC",
    ) ?: return emptyList()
    return cursor.use { rows ->
        val columns = InboxColumns(rows)
        generateSequence { if (rows.moveToNext()) rows else null }
            .mapNotNull { columns.read(it, isWanted) }
            .toList()
    }
}

private class InboxColumns(cursor: Cursor) {
    private val address = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
    private val body = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
    private val date = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
    private val dateSent = cursor.getColumnIndex(Telephony.Sms.DATE_SENT)
    private val sim = SIM_COLUMNS.map(cursor::getColumnIndex).firstOrNull { it >= 0 } ?: -1

    fun read(cursor: Cursor, isWanted: (String) -> Boolean): InboxRow? {
        val sender = cursor.getString(address)?.takeIf(isWanted) ?: return null
        val received = cursor.getLong(date)
        val sent = if (dateSent >= 0) cursor.getLong(dateSent) else 0
        return InboxRow(
            sender = sender,
            body = cursor.getString(body).orEmpty(),
            sentAt = Instant.ofEpochMilli(if (sent > 0) sent else received),
            receivedAt = Instant.ofEpochMilli(received),
            subId = if (sim >= 0 && !cursor.isNull(sim)) cursor.getInt(sim).takeIf { it >= 0 } else null,
        )
    }
}
