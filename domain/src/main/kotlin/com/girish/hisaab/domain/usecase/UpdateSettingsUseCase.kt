package com.girish.hisaab.domain.usecase

import com.girish.hisaab.domain.model.AppSettings
import com.girish.hisaab.domain.model.Outcome
import com.girish.hisaab.domain.model.outcomeOf
import com.girish.hisaab.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveSettingsUseCase @Inject constructor(private val settings: SettingsRepository) {
    operator fun invoke(): Flow<AppSettings> = settings.settings
}

class UpdateSettingsUseCase @Inject constructor(
    private val settings: SettingsRepository,
    private val refreshReminders: RefreshRemindersUseCase,
) {
    suspend operator fun invoke(transform: (AppSettings) -> AppSettings): Outcome<Unit> = outcomeOf {
        settings.update(transform)
        refreshReminders()
    }
}
