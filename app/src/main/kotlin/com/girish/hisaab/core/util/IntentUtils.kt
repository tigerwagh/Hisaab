package com.girish.hisaab.core.util

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

fun Context.appDetailsIntent(): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))

@SuppressLint("BatteryLife") // Sideloaded personal app: see ADR-006.
fun Context.batteryExemptionIntent(): Intent =
    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.fromParts("package", packageName, null))

fun Context.notificationSettingsIntent(): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)

/** Opens the first screen that exists on this phone, ending with App info, which always does. */
fun Context.startFirstAvailable(candidates: List<Intent>) {
    (candidates + appDetailsIntent()).any { intent ->
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (@Suppress("SwallowedException") e: ActivityNotFoundException) {
            false
        } catch (@Suppress("SwallowedException") e: SecurityException) {
            false // Some brands have the screen but don't let other apps open it.
        }
    }
}
