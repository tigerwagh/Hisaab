package com.girish.hisaab.feature.home

sealed interface HomeAction {
    /** Looks for problems again, e.g. after coming back from Android settings. */
    data object CheckHealth : HomeAction

    data object OpenSettings : HomeAction

    data object OpenPhoneSetup : HomeAction

    data object OpenNeedsNote : HomeAction

    data object OpenLimits : HomeAction

    data class OpenTxn(val txnId: Long) : HomeAction
}

/** Where Home can lead. */
interface HomeNavigator {
    fun openSettings()

    fun openPhoneSetup()

    fun openNeedsNote()

    fun openLimits()

    fun openTxn(txnId: Long)
}
