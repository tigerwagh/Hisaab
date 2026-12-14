package com.girish.hisaab.feature.settings

import com.girish.hisaab.domain.model.AppSettings

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    /** Import, re-process or export is running. */
    val isBusy: Boolean = false,
    val canLock: Boolean = false,
    val version: String = "",
)
