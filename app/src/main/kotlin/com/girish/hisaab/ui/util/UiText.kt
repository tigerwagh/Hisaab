package com.girish.hisaab.ui.util

import android.content.Context
import androidx.annotation.StringRes
import com.girish.hisaab.domain.model.DomainError

/** Text chosen by a ViewModel, which has no Context, and turned into words by the screen. */
data class UiText(@param:StringRes val id: Int, val args: List<Any> = emptyList()) {
    constructor(@StringRes id: Int, vararg args: Any) : this(id, args.toList())

    fun resolve(context: Context): String = context.getString(id, *args.toTypedArray())
}

fun DomainError.toUiText() = UiText(message)
