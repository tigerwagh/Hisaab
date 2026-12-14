package com.girish.hisaab.ui

import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.girish.hisaab.ui.navigation.LaunchTarget
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class LaunchTargetTest {
    @Test
    fun from_everyTarget_readsBackWhatWasWritten() {
        val targets = listOf(
            LaunchTarget.Home,
            LaunchTarget.NeedsNote,
            LaunchTarget.Note(1),
            LaunchTarget.Detail(2),
            LaunchTarget.Link(3),
            LaunchTarget.Unreadable(4),
        )

        val read = targets.map { LaunchTarget.from(it.toIntent(ApplicationProvider.getApplicationContext())) }

        assertThat(read).isEqualTo(targets)
    }

    @Test
    fun from_launcherIntent_isNull() = assertThat(LaunchTarget.from(Intent())).isNull()
}
