package com.girish.hisaab.core.permission

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.girish.hisaab.core.util.hasPermission

object AppPermissions {
    val SMS: Array<String> = arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)
    const val PHONE: String = Manifest.permission.READ_PHONE_STATE

    /** Null below Android 13, where notifications need no permission. */
    val notifications: String?
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.POST_NOTIFICATIONS
        } else {
            null
        }

    fun hasSms(context: Context): Boolean = SMS.all(context::hasPermission)

    /** Also false when notifications were switched off in Android settings. */
    fun canNotify(context: Context): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()
}
