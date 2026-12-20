package com.girish.hisaab.data.export

import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.repository.TxnRepository
import com.girish.hisaab.domain.time.AppClock
import com.girish.hisaab.domain.util.csvRow
import com.girish.hisaab.domain.util.toPlainString
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.format.DateTimeFormatter
import javax.inject.Inject

enum class ExportFormat(val mimeType: String, val extension: String) {
    CSV("text/csv", "csv"),
    JSON("application/json", "json"),
}

/** Turns every transaction into text for a file I choose (SPEC NFR-8). */
class TxnExporter @Inject constructor(private val txns: TxnRepository, private val clock: AppClock) {
    private val json = Json { prettyPrint = true }

    suspend fun export(format: ExportFormat): String {
        val rows = txns.all().map(::toRow)
        return when (format) {
            ExportFormat.JSON -> json.encodeToString(rows)

            ExportFormat.CSV -> (listOf(csvRow(COLUMNS)) + rows.map { csvRow(it.cells()) })
                .joinToString(separator = "\r\n", postfix = "\r\n")
        }
    }

    private fun toRow(txn: Txn) = ExportRow(
        id = txn.id,
        date = txn.occurredAt.atZone(clock.zone()).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
        direction = txn.direction.name,
        type = (txn.debitType?.name ?: txn.creditType?.name).orEmpty(),
        status = txn.status.name,
        channel = txn.channel.name,
        amount = txn.amount.toPlainString(),
        payee = txn.payeeName,
        upiId = txn.payeeVpa,
        last4 = txn.instrumentLast4,
        reference = txn.rrn,
        note = txn.note,
        category = txn.category?.name,
        linkedTo = txn.offsetsTxnId,
        source = txn.source.name,
    )

    @Serializable
    private data class ExportRow(
        val id: Long,
        val date: String,
        val direction: String,
        val type: String,
        val status: String,
        val channel: String,
        val amount: String,
        val payee: String?,
        val upiId: String?,
        val last4: String?,
        val reference: String?,
        val note: String?,
        val category: String?,
        val linkedTo: Long?,
        val source: String,
    ) {
        fun cells(): List<String?> = listOf(
            id.toString(), date, direction, type, status, channel, amount, payee, upiId, last4, reference, note,
            category, linkedTo?.toString(), source,
        )
    }

    private companion object {
        val COLUMNS = listOf(
            "id", "date", "direction", "type", "status", "channel", "amount", "payee", "upiId", "last4", "reference",
            "note", "category", "linkedTo", "source",
        )
    }
}
