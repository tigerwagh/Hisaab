package com.girish.hisaab.notify

import android.app.Notification
import android.app.NotificationManager
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.hilt.work.HiltWorkerFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.testing.WorkManagerTestInitHelper
import com.girish.hisaab.core.constants.IntentKeys
import com.girish.hisaab.core.constants.NotificationChannels
import com.girish.hisaab.core.constants.NotificationIds
import com.girish.hisaab.domain.model.IncomingSms
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.PeriodType
import com.girish.hisaab.domain.model.SmsOrigin
import com.girish.hisaab.domain.model.Txn
import com.girish.hisaab.domain.repository.SettingsRepository
import com.girish.hisaab.domain.repository.TxnRepository
import com.girish.hisaab.domain.time.AppClock
import com.girish.hisaab.domain.usecase.IngestSmsUseCase
import com.girish.hisaab.domain.usecase.LimitEdit
import com.girish.hisaab.domain.usecase.SaveLimitsUseCase
import com.google.common.truth.Truth.assertThat
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.shadows.ShadowLooper
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/** The real app from SMS to notification and back, with its real database (SPEC flows F2, F3, F5 and F6). */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class PaymentFlowTest {
    @get:Rule val hilt = HiltAndroidRule(this)

    @Inject lateinit var ingest: IngestSmsUseCase

    @Inject lateinit var txns: TxnRepository

    @Inject lateinit var saveLimits: SaveLimitsUseCase

    @Inject lateinit var settings: SettingsRepository

    @Inject lateinit var factory: NotificationFactory

    @Inject lateinit var workers: HiltWorkerFactory

    @Inject lateinit var clock: AppClock

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager = context.getSystemService(NotificationManager::class.java)

    @Before
    fun setUp() {
        hilt.inject()
        // Robolectric stamps notifications with its own clock, which starts at zero.
        SystemClock.setCurrentTimeMillis(clock.now().toEpochMilli())
        val config = Configuration.Builder().setWorkerFactory(workers).build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
        factory.createChannels()
        runBlocking { settings.update { it.copy(quickNotes = listOf("Chai"), showDetailsOnLockScreen = false) } }
    }

    @Test
    fun debitSms_received_asksWhatItWasFor() = runBlocking<Unit> {
        val txn = receive(amount = 250, rrn = "000000000001")

        val shown = notificationOf(txn)
        assertThat(shown.title()).isEqualTo("₹250 paid to TEST SHOP")
        assertThat(shown.text()).isEqualTo("What was this for?")
        assertThat(shown.channelId).isEqualTo(NotificationChannels.PAYMENTS)
        // An expense needs a category too, so its button opens the note sheet instead of a reply box (SPEC FR-K3).
        assertThat(shown.actions.map { it.title.toString() }).containsExactly("Add details", "Later").inOrder()
        assertThat(shown.actions.first().remoteInputs).isNull()
        assertThat(shown.actions.first().actionIntent.isActivity).isTrue()
    }

    @Test
    fun creditSms_received_keepsTheReplyBox() = runBlocking<Unit> {
        val credit = receiveCredit(amount = 500, rrn = "000000000021")

        val shown = notificationOf(credit)
        assertThat(
            shown.actions.map {
                it.title.toString()
            },
        ).containsExactly("Add note", "↩ Money back", "Later").inOrder()
        assertThat(shown.actions.first().remoteInputs.single().choices.toList()).containsExactly("Chai")
    }

    @Test
    fun prompt_lockedPhone_hidesAmountAndPayee() = runBlocking<Unit> {
        val shown = notificationOf(receive(amount = 250, rrn = "000000000002"))

        assertThat(shown.visibility).isEqualTo(Notification.VISIBILITY_PRIVATE)
        assertThat(shown.publicVersion.title()).isEqualTo("New transaction")
        assertThat(shown.publicVersion.text()).isEqualTo("Unlock to add a note")
    }

    @Test
    fun reply_typedNote_savesAndClosesPrompt() = runBlocking<Unit> {
        val txn = receiveCredit(amount = 300, rrn = "000000000003")
        val action = notificationOf(txn).actions.first()
        val intent = Intent()
        RemoteInput.addResultsToIntent(
            action.remoteInputs,
            intent,
            Bundle().apply { putCharSequence(IntentKeys.EXTRA_NOTE, "biryani") },
        )

        action.actionIntent.send(context, 0, intent)
        ShadowLooper.idleMainLooper()

        waitUntil { txns.get(txn.id)?.note == "biryani" }
        waitUntil { active(txn) == null }
    }

    /** A reply box on an expense can only be from a notification posted before the update that added categories. */
    @Test
    fun oldReplyBox_onAnExpense_keepsTheNoteAndAsksForTheCategory() = runBlocking<Unit> {
        val txn = receive(amount = 300, rrn = "000000000022")
        val reply = Intent(context, NoteReplyReceiver::class.java)
            .setAction(IntentKeys.ACTION_REPLY)
            .putExtra(IntentKeys.EXTRA_TXN_ID, txn.id)
        RemoteInput.addResultsToIntent(
            arrayOf(RemoteInput.Builder(IntentKeys.EXTRA_NOTE).build()),
            reply,
            Bundle().apply { putCharSequence(IntentKeys.EXTRA_NOTE, "biryani") },
        )

        context.sendBroadcast(reply)
        ShadowLooper.idleMainLooper()

        waitUntil { txns.get(txn.id)?.note == "biryani" }
        assertThat(txns.get(txn.id)?.needsNote).isTrue()
        waitUntil { active(txn)?.actions?.first()?.title?.toString() == "Add details" }
    }

    @Test
    fun later_tapped_closesPromptAndKeepsQuestionOpen() = runBlocking<Unit> {
        val txn = receive(amount = 300, rrn = "000000000004")

        notificationOf(txn).actions.last().actionIntent.send()
        ShadowLooper.idleMainLooper()

        waitUntil { active(txn) == null }
        assertThat(txns.get(txn.id)?.needsNote).isTrue()
    }

    @Test
    fun payment_crossesDailyLimit_alertsAndWarnsInPrompt() = runBlocking<Unit> {
        saveLimits(listOf(LimitEdit.SetAmount(PeriodType.DAY, Money.ofRupees(500))), silent = true)

        val txn = receive(amount = 550, rrn = "000000000005")

        val alert = manager.activeNotifications.single { it.id == NotificationIds.forLimit(PeriodType.DAY, false) }
        assertThat(alert.notification.title()).isEqualTo("Daily limit crossed")
        assertThat(alert.notification.text()).isEqualTo("₹550 of ₹500 (+₹50)")
        assertThat(notificationOf(txn).text()).contains("⚠ ₹50 over daily limit")
    }

    @Test
    fun fourPayments_atOnce_areGrouped() = runBlocking<Unit> {
        repeat(4) { receive(amount = 100L + it, rrn = "00000000001$it") }

        val summary = manager.activeNotifications.single { it.id == NotificationIds.PROMPT_SUMMARY }.notification
        assertThat(summary.title()).isEqualTo("4 new transactions")
    }

    private suspend fun receive(amount: Long, rrn: String): Txn {
        val body = "Sent Rs.$amount.00\nFrom HDFC Bank A/C *0000\nTo TEST SHOP\nOn ${today()}\nRef $rrn"
        ingest(IncomingSms("JD-HDFCBK-S", body, clock.now(), clock.now(), subId = 1, origin = SmsOrigin.LIVE))
        return txns.all().single { it.rrn == rrn }
    }

    private suspend fun receiveCredit(amount: Long, rrn: String): Txn {
        val on = clock.now().atZone(clock.zone()).format(DateTimeFormatter.ofPattern("dd-MM-yy"))
        val body = "Money Received - INR $amount.00 in your HDFC Bank A/c xx0000 on $on " +
            "by test@oksbi (UPI Ref No. $rrn)"
        ingest(IncomingSms("JD-HDFCBK-S", body, clock.now(), clock.now(), subId = 1, origin = SmsOrigin.LIVE))
        return txns.all().single { it.rrn == rrn }
    }

    private fun today(): String =
        clock.now().atZone(clock.zone()).format(DateTimeFormatter.ofPattern("dd/MM/yy"))

    private fun active(txn: Txn) =
        manager.activeNotifications.find { it.id == NotificationIds.forTxn(txn.id) }?.notification

    private fun notificationOf(txn: Txn): Notification = requireNotNull(active(txn))

    private fun Notification.title() = extras.getCharSequence(Notification.EXTRA_TITLE).toString()

    private fun Notification.text() = extras.getCharSequence(Notification.EXTRA_TEXT).toString()

    private suspend fun waitUntil(condition: suspend () -> Boolean) = withTimeout(10_000) {
        while (!condition()) delay(50)
    }
}
