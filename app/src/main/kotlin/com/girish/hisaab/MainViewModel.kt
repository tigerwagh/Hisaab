package com.girish.hisaab

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.girish.hisaab.core.lock.AppLock
import com.girish.hisaab.domain.usecase.ObserveNeedsNoteUseCase
import com.girish.hisaab.domain.usecase.ObserveSettingsUseCase
import com.girish.hisaab.ui.navigation.TabBadges
import com.girish.hisaab.ui.util.asUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

data class MainUiState(
    val screen: MainScreen = MainScreen.LOADING,
    val hideInRecents: Boolean = false,
    val badges: TabBadges = TabBadges(),
)

enum class MainScreen { LOADING, ONBOARDING, LOCKED, READY }

/** Decides what the app opens with: setup, the lock screen or Home. */
@HiltViewModel
class MainViewModel @Inject constructor(
    observeSettings: ObserveSettingsUseCase,
    needsNote: ObserveNeedsNoteUseCase,
    appLock: AppLock,
) : ViewModel() {
    val uiState: StateFlow<MainUiState> =
        combine(observeSettings(), needsNote(), appLock.isUnlocked) { settings, open, isUnlocked ->
            MainUiState(
                screen = when {
                    !settings.onboardingDone -> MainScreen.ONBOARDING
                    settings.appLockEnabled && !isUnlocked && appLock.isAvailable() -> MainScreen.LOCKED
                    else -> MainScreen.READY
                },
                hideInRecents = settings.hideInRecents,
                badges = TabBadges(open.txns.count { it.isDebit }, open.txns.count { it.isCredit }),
            )
        }.asUiState(viewModelScope, MainUiState())
}
