package com.girish.hisaab.data.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.girish.hisaab.data.db.testDatabase
import com.girish.hisaab.domain.builders.aCredit
import com.girish.hisaab.domain.builders.aDebit
import com.girish.hisaab.domain.builders.rupees
import com.girish.hisaab.domain.fakes.FakeClock
import com.girish.hisaab.domain.fakes.ist
import com.girish.hisaab.domain.model.AlertKind
import com.girish.hisaab.domain.model.AlertRecord
import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.DebitType
import com.girish.hisaab.domain.model.Direction
import com.girish.hisaab.domain.model.LimitMode
import com.girish.hisaab.domain.model.LimitSetting
import com.girish.hisaab.domain.model.LimitSettings
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.ParseStatus
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.domain.model.RawSms
import com.girish.hisaab.domain.model.SmsOrigin
import com.girish.hisaab.domain.model.TxnStatus
import com.girish.hisaab.domain.model.total
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class RoomRepositoriesTest {
    private val database = testDatabase()
    private val txns = RoomTxnRepository(database.txnDao())
    private val spend = RoomSpendRepository(database.txnDao())
    private val rawSms = RoomRawSmsRepository(database.rawSmsDao())
    private val limits = RoomLimitRepository(database.limitDao(), FakeClock())
    private val alertLog = RoomAlertLogRepository(database.alertLogDao())
    private val dayStart = ist("2026-12-12T00:00")
    private val dayEnd = ist("2026-12-13T00:00")

    @After
    fun close() = database.close()

    @Test
    fun txn_roundTrip_keepsEveryField() = runTest {
        val saved = txns.insert(aDebit(note = "चाय ☕", vpa = "test@okhdfc", rrn = "000000000001"))
        assertThat(txns.get(saved.id)).isEqualTo(saved)
        txns.update(saved.copy(note = "dinner", edited = true))
        assertThat(txns.get(saved.id)?.note).isEqualTo("dinner")
    }

    @Test
    fun rrn_isUniquePerDirection() = runTest {
        txns.insert(aDebit(rrn = "000000000001"))
        txns.insert(aCredit(rrn = "000000000001"))
        assertThat(txns.findByRrn(Direction.CREDIT, "000000000001")?.isCredit).isTrue()
        assertThrows(SQLiteConstraintException::class.java) { insertNow(aDebit(rrn = "000000000001")) }
    }

    @Test
    fun countableSpend_followsTheMoneyRules() = runTest {
        val dinner = txns.insert(aDebit(2000.rupees))
        txns.insert(aDebit(100.rupees, status = TxnStatus.PENDING))
        txns.insert(aDebit(999.rupees, status = TxnStatus.FAILED))
        txns.insert(aDebit(999.rupees, status = TxnStatus.REVERSED))
        txns.insert(aDebit(999.rupees, type = DebitType.CARD_BILL))
        txns.insert(aDebit(50.rupees, dayStart))
        txns.insert(aDebit(999.rupees, dayEnd))
        txns.insert(aCredit(700.rupees)) // not linked, so it changes nothing
        // Paid back a week later, still lowers this day (SPEC FR-O2)
        txns.insert(aCredit(1500.rupees, ist("2026-12-20T10:00"), offsets = dinner.id))

        assertThat(spend.countableSpend(dayStart, dayEnd)).isEqualTo(650.rupees)
        assertThat(spend.observeCountableSpend(dayStart, dayEnd).first()).isEqualTo(650.rupees)
        assertThat(spend.observeCountableDebits(dayStart, dayEnd).first().map { it.amount })
            .containsExactly(500.rupees, 100.rupees, 50.rupees)

        txns.insert(aCredit(900.rupees, offsets = dinner.id))
        assertThat(spend.countableSpend(dayStart, dayEnd)).isEqualTo(150.rupees)
        assertThat(spend.countableSpend(Instant.EPOCH, dayStart)).isEqualTo(Money.ZERO)
    }

    @Test
    fun expenses_areTheRowsBehindCountableSpend_withTheirCategory() = runTest {
        val dinner = txns.insert(aDebit(2000.rupees, ist("2026-12-12T20:00"), note = "d", category = Category.FOOD))
        txns.insert(aDebit(100.rupees, ist("2026-12-12T09:00"), status = TxnStatus.PENDING))
        txns.insert(aDebit(999.rupees, status = TxnStatus.FAILED))
        txns.insert(aDebit(999.rupees, type = DebitType.SELF_TRANSFER))
        txns.insert(aDebit(999.rupees, dayEnd))
        txns.insert(aCredit(500.rupees, offsets = dinner.id))

        val expenses = spend.observeExpenses(dayStart, dayEnd).first()

        assertThat(expenses.map { it.txn.amount }).containsExactly(2000.rupees, 100.rupees).inOrder()
        assertThat(expenses.first().txn.category).isEqualTo(Category.FOOD)
        assertThat(expenses.map { it.countable }.total()).isEqualTo(spend.countableSpend(dayStart, dayEnd))
    }

    @Test
    fun lists_showLinks_andSearchLiterally() = runTest {
        val debit = txns.insert(aDebit(500.rupees, payee = "SWIGGY", note = "50% off_lunch"))
        val credit = txns.insert(aCredit(200.rupees, offsets = debit.id))

        val item = txns.observeList(Direction.DEBIT, "wig").first().single()
        assertThat(item.returned).isEqualTo(200.rupees)
        assertThat(item.countable).isEqualTo(300.rupees)
        assertThat(txns.observeList(Direction.DEBIT, "50%").first()).hasSize(1)
        assertThat(txns.observeList(Direction.DEBIT, "5%f").first()).isEmpty()
        assertThat(txns.observeList(Direction.DEBIT, "offxlunch").first()).isEmpty()
        assertThat(txns.observe(credit.id).first()?.linkedDebit?.payee).isEqualTo("SWIGGY")
        assertThat(txns.observeOffsetsOf(debit.id).first()).containsExactly(credit)
        assertThat(txns.observeRecent(1).first()).hasSize(1)
        assertThat(txns.observe(99).first()).isNull()
    }

    @Test
    fun delete_unlinksCredits_andReopensTheSms() = runTest {
        val debit = txns.insert(aDebit())
        val credit = txns.insert(aCredit(offsets = debit.id))
        val sms = requireNotNull(rawSms.insertIfAbsent(anSms()))
        rawSms.update(sms.copy(parseStatus = ParseStatus.PARSED, parserVersion = 1, txnId = debit.id))

        txns.delete(debit.id)

        assertThat(txns.get(credit.id)?.offsetsTxnId).isNull()
        assertThat(rawSms.observeUnreadable().first().single().txnId).isNull()
    }

    @Test
    fun databaseRules_rejectImpossibleRows() = runTest {
        txns.insert(aDebit())
        listOf(
            "UPDATE txn SET amount_paise = 0",
            "UPDATE txn SET credit_type = 'INCOME'",
            "UPDATE txn SET debit_type = NULL",
            "UPDATE txn SET offsets_txn_id = 1",
        ).forEach { sql ->
            assertThrows(sql, SQLiteConstraintException::class.java) {
                database.openHelper.writableDatabase.execSQL(sql)
            }
        }
    }

    @Test
    fun rawSms_duplicatesTwinsAndRetention() = runTest {
        val first = requireNotNull(rawSms.insertIfAbsent(anSms()))
        assertThat(rawSms.insertIfAbsent(anSms())).isNull()
        val window = Duration.ofMinutes(10)
        val shifted = anSms(hash = "other", at = first.receivedAt.plusSeconds(5))
        assertThat(rawSms.hasTwin(shifted, window)).isTrue()
        assertThat(rawSms.hasTwin(shifted.copy(body = "different"), window)).isFalse()
        assertThat(rawSms.hasTwin(anSms("x", first.receivedAt.plusSeconds(9999)), window)).isFalse()

        assertThat(rawSms.unprocessed()).containsExactly(first)
        assertThat(rawSms.observeLatest().first()).isEqualTo(first)
        assertThat(rawSms.countRecoveredSince(Instant.EPOCH)).isEqualTo(0)
        rawSms.clearBodiesBefore(first.receivedAt.plusSeconds(1))
        assertThat(rawSms.get(first.id)?.body).isNull()
        assertThat(rawSms.allWithBody()).isEmpty()
    }

    @Test
    fun limits_roundTrip() = runTest {
        assertThat(limits.get()).isEqualTo(LimitSettings())
        val settings = LimitSettings().with(LimitSetting(PeriodType.WEEK, LimitMode.MANUAL, 2000.rupees))
        limits.save(settings)
        limits.save(settings)
        assertThat(limits.observe().first()).isEqualTo(settings)
    }

    @Test
    fun alertLog_firesOncePerThreshold_butPaceOncePerForecast() = runTest {
        val breach = AlertRecord(AlertKind.LIMIT_BREACH, PeriodType.WEEK, dayStart, 2000.rupees, dayStart)
        assertThat(alertLog.insertIfAbsent(breach)).isTrue()
        assertThat(alertLog.insertIfAbsent(breach.copy(firedAt = dayEnd))).isFalse()
        assertThat(alertLog.insertIfAbsent(breach.copy(threshold = 2100.rupees))).isTrue()

        val pace =
            AlertRecord(AlertKind.PACE, PeriodType.MONTH, dayStart, 1.rupees, dayStart, LocalDate.of(2026, 12, 22))
        assertThat(alertLog.lastPaceAlert()).isNull()
        assertThat(alertLog.insertIfAbsent(pace)).isTrue()
        assertThat(alertLog.lastPaceAlert()).isEqualTo(pace)
    }

    @Test
    fun transaction_rollsBackTogether() = runTest {
        runCatching {
            RoomTransactionRunner(database).inTransaction {
                txns.insert(aDebit())
                error("stop")
            }
        }
        assertThat(txns.all()).isEmpty()
    }

    private fun insertNow(txn: com.girish.hisaab.domain.model.Txn) =
        kotlinx.coroutines.runBlocking { txns.insert(txn) }

    private fun anSms(hash: String = "hash", at: Instant = ist("2026-12-12T14:00")) =
        RawSms(0, hash, "JD-HDFCBK-S", "HDFCBK", "text", at, at, subId = 1, origin = SmsOrigin.LIVE)
}
