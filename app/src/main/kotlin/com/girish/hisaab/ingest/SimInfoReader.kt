package com.girish.hisaab.ingest

import android.annotation.SuppressLint
import android.content.Context
import android.telephony.SubscriptionInfo
import android.telephony.SubscriptionManager
import androidx.core.content.getSystemService
import com.girish.hisaab.core.permission.AppPermissions
import com.girish.hisaab.core.util.hasPermission
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

data class SimInfo(val slot: Int, val carrier: String)

/** SIM names, when I allowed the optional phone permission (ARCHITECTURE ADR-007). */
class SimInfoReader @Inject constructor(@param:ApplicationContext private val context: Context) {
    fun canRead(): Boolean = context.hasPermission(AppPermissions.PHONE)

    /** Null when the SIM isn't in the phone or the permission is missing. */
    fun find(subId: Int): SimInfo? = activeSims().find { it.subscriptionId == subId }?.let {
        SimInfo(slot = it.simSlotIndex + 1, carrier = it.carrierName?.toString().orEmpty())
    }

    @SuppressLint("MissingPermission") // Checked by canRead().
    private fun activeSims(): List<SubscriptionInfo> {
        if (!canRead()) return emptyList()
        return context.getSystemService<SubscriptionManager>()?.activeSubscriptionInfoList.orEmpty()
    }
}
