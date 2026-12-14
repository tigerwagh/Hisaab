package com.girish.hisaab.ui.util

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

private const val STOP_AFTER_MS = 5_000L

/** Screen state that stops listening to the database shortly after the screen is gone. */
fun <T> Flow<T>.asUiState(scope: CoroutineScope, initial: T): StateFlow<T> =
    stateIn(scope, SharingStarted.WhileSubscribed(STOP_AFTER_MS), initial)
