package com.girish.hisaab.notify

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.getSystemService
import com.girish.hisaab.core.constants.NotificationChannels
import com.girish.hisaab.core.constants.NotificationIds
import com.girish.hisaab.core.permission.AppPermissions
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject

/** Shows and removes notifications. Does nothing when I haven't allowed them. */
class NotificationPoster @Inject constructor(@param:ApplicationContext private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    @SuppressLint("MissingPermission") // canNotify() covers it.
    fun post(id: Int, notification: Notification) {
        if (AppPermissions.canNotify(context)) manager.notify(id, notification)
    }

    fun cancel(id: Int) = manager.cancel(id)

    fun isShowing(id: Int): Boolean = active().any { it.id == id }

    /** IDs of the prompts on screen posted at or after [since], without the summary. */
    fun promptsSince(since: Instant = Instant.EPOCH): Set<Int> = active()
        .filter { it.notification.group == NotificationChannels.GROUP_PROMPTS }
        .filter { it.id != NotificationIds.PROMPT_SUMMARY && it.postTime >= since.toEpochMilli() }
        .map { it.id }
        .toSet()

    private fun active() = context.getSystemService<NotificationManager>()?.activeNotifications.orEmpty()
}
