package com.girish.hisaab.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// Table layout: ARCHITECTURE §9. Enums are stored by name, times as UTC epoch millis, money as paise.

@Entity(
    tableName = "txn",
    foreignKeys = [
        ForeignKey(
            entity = TxnEntity::class,
            parentColumns = ["id"],
            childColumns = ["offsets_txn_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        // A refund can carry the same RRN as the payment it returns, so RRNs are unique per direction.
        Index(value = ["direction", "rrn"], unique = true),
        Index(value = ["direction", "occurred_at"]),
        Index(value = ["note_status"]),
        Index(value = ["offsets_txn_id"]),
    ],
)
data class TxnEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val direction: String,
    val status: String,
    val channel: String,
    @ColumnInfo(name = "debit_type") val debitType: String?,
    @ColumnInfo(name = "credit_type") val creditType: String?,
    @ColumnInfo(name = "amount_paise") val amountPaise: Long,
    @ColumnInfo(name = "occurred_at") val occurredAt: Long,
    @ColumnInfo(name = "payee_name") val payeeName: String?,
    @ColumnInfo(name = "payee_vpa") val payeeVpa: String?,
    @ColumnInfo(name = "instrument_last4") val instrumentLast4: String?,
    val rrn: String?,
    val note: String?,
    /** Added in schema 2 (SPEC FR-K1). Null for credits and for payments noted before that. */
    val category: String?,
    @ColumnInfo(name = "note_status") val noteStatus: String,
    @ColumnInfo(name = "offsets_txn_id") val offsetsTxnId: Long?,
    val source: String,
    val edited: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

/** A row of the list query: the transaction, what was paid back, and the debit it's linked to. */
data class TxnWithLinksRow(
    @Embedded val txn: TxnEntity,
    @ColumnInfo(name = "returned_paise") val returnedPaise: Long,
    @ColumnInfo(name = "linked_amount_paise") val linkedAmountPaise: Long?,
    @ColumnInfo(name = "linked_payee") val linkedPayee: String?,
    @ColumnInfo(name = "linked_occurred_at") val linkedOccurredAt: Long?,
)

data class DatedAmountRow(
    @ColumnInfo(name = "occurred_at") val occurredAt: Long,
    @ColumnInfo(name = "countable_paise") val countablePaise: Long,
)

@Entity(
    tableName = "raw_sms",
    foreignKeys = [
        ForeignKey(
            entity = TxnEntity::class,
            parentColumns = ["id"],
            childColumns = ["txn_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["identity_hash"], unique = true),
        Index(value = ["txn_id"]),
        Index(value = ["parse_status"]),
        Index(value = ["received_at"]),
    ],
)
data class RawSmsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    @ColumnInfo(name = "identity_hash") val identityHash: String,
    @ColumnInfo(name = "sender_raw") val senderRaw: String,
    @ColumnInfo(name = "sender_core") val senderCore: String,
    val body: String?,
    @ColumnInfo(name = "smsc_at") val smscAt: Long,
    @ColumnInfo(name = "received_at") val receivedAt: Long,
    @ColumnInfo(name = "sub_id") val subId: Int?,
    @ColumnInfo(name = "parse_status") val parseStatus: String,
    @ColumnInfo(name = "message_type") val messageType: String?,
    @ColumnInfo(name = "parser_version") val parserVersion: Int,
    val origin: String,
    @ColumnInfo(name = "txn_id") val txnId: Long?,
)

@Entity(tableName = "limit_setting", primaryKeys = ["period", "scope"])
data class LimitSettingEntity(
    val period: String,
    val scope: String,
    val mode: String,
    @ColumnInfo(name = "amount_paise") val amountPaise: Long?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

/** The unique index is what makes "each alert at most once" true (SPEC FR-L8). */
@Entity(
    tableName = "alert_log",
    indices = [
        Index(value = ["kind", "period", "period_start", "threshold_paise", "forecast_day"], unique = true),
    ],
)
data class AlertLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long,
    val kind: String,
    val period: String,
    @ColumnInfo(name = "period_start") val periodStart: Long,
    @ColumnInfo(name = "threshold_paise") val thresholdPaise: Long,
    /** PACE rows only: the forecast crossing date as days since 1970. 0 for limit alerts, never null. */
    @ColumnInfo(name = "forecast_day") val forecastDay: Long,
    val silent: Boolean,
    @ColumnInfo(name = "fired_at") val firedAt: Long,
)
