package com.girish.hisaab.core.util

import android.content.Intent
import android.telephony.SubscriptionManager

private const val LEGACY_EXTRA = "subscription"

/** The SIM an SMS broadcast arrived on, or null when the phone doesn't say. */
fun Intent.smsSubscriptionId(): Int? = listOf(SubscriptionManager.EXTRA_SUBSCRIPTION_INDEX, LEGACY_EXTRA)
    .map { getIntExtra(it, SubscriptionManager.INVALID_SUBSCRIPTION_ID) }
    .firstOrNull { it != SubscriptionManager.INVALID_SUBSCRIPTION_ID }
