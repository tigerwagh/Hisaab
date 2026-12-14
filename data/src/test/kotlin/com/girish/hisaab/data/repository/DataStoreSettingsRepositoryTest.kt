package com.girish.hisaab.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.girish.hisaab.domain.fakes.ist
import com.girish.hisaab.domain.model.AppSettings
import com.girish.hisaab.domain.model.NightPause
import com.girish.hisaab.domain.model.ReminderInterval
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalTime

class DataStoreSettingsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun settings_defaultsThenRoundTrip() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(folder.root, "settings.preferences_pb")
        }
        val repository = DataStoreSettingsRepository(store)
        assertThat(repository.settings.first()).isEqualTo(AppSettings())

        val changed = AppSettings(
            onboardingDone = true,
            reminderInterval = ReminderInterval.DailyAt(LocalTime.of(21, 15)),
            nightPause = NightPause(false, LocalTime.of(23, 0), LocalTime.of(7, 30)),
            quickNotes = listOf("Chai", "Lunch, office"),
            showDetailsOnLockScreen = true,
            senderAllowlist = setOf("TESTBK"),
            bankSimSubId = 2,
            rawRetentionDays = 30,
            appLockEnabled = true,
            hideInRecents = true,
            historyImportedAt = ist("2026-12-12T14:00"),
            lastReconciledAt = ist("2026-12-12T15:00"),
            lastReminderAt = ist("2026-12-12T16:00"),
        )
        repository.update { changed }
        assertThat(repository.settings.first()).isEqualTo(changed)

        repository.update { it.copy(reminderInterval = ReminderInterval.Off, bankSimSubId = null) }
        assertThat(repository.settings.first().reminderInterval).isEqualTo(ReminderInterval.Off)
        assertThat(repository.settings.first().bankSimSubId).isNull()
    }
}
