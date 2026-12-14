package com.girish.hisaab.domain.constants

/** Notes the app writes itself for info-only transactions (SPEC FR-N4). Stored as data, like any note. */
object NoteConstants {
    const val FAILED = "Failed payment"
    const val REVERSAL = "Failed payment returned"
    const val MAX_QUICK_NOTES = 3
}
