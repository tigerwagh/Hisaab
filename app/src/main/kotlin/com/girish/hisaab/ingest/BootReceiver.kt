package com.girish.hisaab.ingest

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.girish.hisaab.work.WorkScheduler
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** After a restart, recovers SMS that arrived before the phone was first unlocked. */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {
    @Inject lateinit var scheduler: WorkScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val expected = intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        if (expected) scheduler.catchUp()
    }
}
