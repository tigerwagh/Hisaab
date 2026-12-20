package com.girish.hisaab.ui.util

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.girish.hisaab.R
import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.Channel
import com.girish.hisaab.domain.model.CreditType
import com.girish.hisaab.domain.model.DebitType
import com.girish.hisaab.domain.model.DomainError
import com.girish.hisaab.domain.model.LimitMode
import com.girish.hisaab.domain.model.PeriodType

// The words and icons for domain values, shared by screens and notifications.

@get:StringRes
val Channel.label: Int
    get() = when (this) {
        Channel.UPI -> R.string.channel_upi
        Channel.DEBIT_CARD -> R.string.channel_debit_card
        Channel.CREDIT_CARD -> R.string.channel_credit_card
        Channel.ATM -> R.string.channel_atm
        Channel.NETBANKING -> R.string.channel_netbanking
        Channel.AUTOPAY -> R.string.channel_autopay
        Channel.OTHER -> R.string.channel_other
    }

@get:DrawableRes
val Channel.icon: Int
    get() = when (this) {
        Channel.UPI -> R.drawable.ic_currency_rupee
        Channel.DEBIT_CARD, Channel.CREDIT_CARD -> R.drawable.ic_credit_card
        Channel.ATM -> R.drawable.ic_local_atm
        Channel.NETBANKING -> R.drawable.ic_account_balance
        Channel.AUTOPAY -> R.drawable.ic_autorenew
        Channel.OTHER -> R.drawable.ic_more_horiz
    }

@get:StringRes
val DebitType.label: Int
    get() = when (this) {
        DebitType.EXPENSE -> R.string.debit_type_expense
        DebitType.SELF_TRANSFER -> R.string.debit_type_self_transfer
        DebitType.INVESTMENT -> R.string.debit_type_investment
        DebitType.CARD_BILL -> R.string.debit_type_card_bill
    }

@get:StringRes
val CreditType.label: Int
    get() = when (this) {
        CreditType.INCOME -> R.string.credit_type_income
        CreditType.REFUND -> R.string.credit_type_refund
        CreditType.MONEY_BACK -> R.string.credit_type_money_back
        CreditType.REVERSAL -> R.string.credit_type_reversal
        CreditType.SELF_TRANSFER -> R.string.credit_type_self_transfer
    }

/** Null means a payment noted before categories existed. */
@get:StringRes
val Category?.label: Int
    get() = when (this) {
        Category.FOOD -> R.string.category_food
        Category.DRINKS -> R.string.category_drinks
        Category.TRAVEL -> R.string.category_travel
        Category.GROCERIES -> R.string.category_groceries
        Category.SHOPPING -> R.string.category_shopping
        Category.RENT -> R.string.category_rent
        Category.ENTERTAINMENT -> R.string.category_entertainment
        Category.OTHERS -> R.string.category_others
        null -> R.string.category_none
    }

@get:StringRes
val PeriodType.label: Int
    get() = when (this) {
        PeriodType.DAY -> R.string.period_day
        PeriodType.WEEK -> R.string.period_week
        PeriodType.MONTH -> R.string.period_month
    }

@get:StringRes
val LimitMode.label: Int
    get() = when (this) {
        LimitMode.MANUAL -> R.string.limit_mode_manual
        LimitMode.AUTO -> R.string.limit_mode_auto
        LimitMode.OFF -> R.string.limit_mode_off
        LimitMode.OPEN -> R.string.limit_mode_open
    }

@get:StringRes
val DomainError.message: Int
    get() = when (this) {
        DomainError.EMPTY_NOTE -> R.string.error_empty_note
        DomainError.MISSING_CATEGORY -> R.string.error_missing_category
        DomainError.INVALID_AMOUNT -> R.string.error_invalid_amount
        DomainError.NOT_FOUND -> R.string.error_not_found
        DomainError.NOT_ALLOWED -> R.string.error_not_allowed
        DomainError.NO_PERMISSION -> R.string.error_no_permission
        DomainError.STORAGE -> R.string.error_storage
    }
