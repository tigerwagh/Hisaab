package com.girish.hisaab.ingest

import android.content.BroadcastReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber

/** Android allows a receiver about 10 seconds. Anything unfinished is picked up by reconciliation. */
private const val TIME_LIMIT_MS = 9_000L

/** Runs [block] after onReceive returns, keeping the app alive until it's done. */
@Suppress("TooGenericExceptionCaught") // A crash here would lose the broadcast for good; reconciliation retries it.
fun BroadcastReceiver.runAsync(scope: CoroutineScope, block: suspend () -> Unit) {
    val pending = goAsync()
    scope.launch {
        try {
            withTimeoutOrNull(TIME_LIMIT_MS) { block() }
        } catch (e: Exception) {
            Timber.e("Receiver failed: %s", e.javaClass.simpleName)
        } finally {
            pending?.finish()
        }
    }
}
