package com.girish.hisaab.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.girish.hisaab.R
import com.girish.hisaab.domain.model.Direction
import kotlinx.serialization.Serializable

@Serializable data object HomeDestination

@Serializable data object DebitsDestination

@Serializable data object CreditsDestination

@Serializable data object LimitsDestination

@Serializable data object InsightsDestination

@Serializable data object NeedsNoteDestination

@Serializable data object SettingsDestination

@Serializable data object PhoneSetupDestination

/** The bottom bar (SPEC §8.3). */
enum class Tab(val destination: Any, @param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    HOME(HomeDestination, R.string.tab_home, R.drawable.ic_home),
    DEBITS(DebitsDestination, R.string.tab_debits, R.drawable.ic_receipt_long),
    CREDITS(CreditsDestination, R.string.tab_credits, R.drawable.ic_south_west),
    INSIGHTS(InsightsDestination, R.string.tab_insights, R.drawable.ic_donut),
    LIMITS(LimitsDestination, R.string.tab_limits, R.drawable.ic_speed),
}

/** The bottom sheets. They can open over any screen, including from a notification. */
@Serializable
sealed interface Sheet {
    @Serializable
    data class Note(val txnId: Long, val oneByOne: Boolean = false) : Sheet

    @Serializable
    data class Detail(val txnId: Long) : Sheet

    @Serializable
    data class Link(val creditId: Long) : Sheet

    @Serializable
    data class AddManual(val direction: Direction) : Sheet

    @Serializable
    data class EnterSms(val smsId: Long) : Sheet

    @Serializable
    data class EditTxn(val txnId: Long) : Sheet
}
