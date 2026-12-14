package com.girish.hisaab.domain.constants

object OffsetConstants {
    const val LOOKBACK_DAYS = 60L

    /** Money back is often an equal share of a bill: try 1 to 4 shares when ranking (ARCHITECTURE §10.8). */
    const val MAX_SPLIT = 4

    /** How far back an M8 "payment received" looks for the M7 bill payment it belongs to. */
    const val CARD_BILL_LOOKBACK_DAYS = 7L
}
