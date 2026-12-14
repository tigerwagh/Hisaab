package com.girish.hisaab.feature.phonesetup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.girish.hisaab.core.health.HealthChecker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PhoneSetupViewModel @Inject constructor(private val health: HealthChecker) : ViewModel() {
    private val _uiState = MutableStateFlow(PhoneSetupUiState())
    val uiState: StateFlow<PhoneSetupUiState> = _uiState.asStateFlow()

    fun onAction(action: PhoneSetupAction) {
        if (action == PhoneSetupAction.Refresh) {
            viewModelScope.launch { _uiState.value = PhoneSetupUiState(health.check()) }
        }
    }
}
