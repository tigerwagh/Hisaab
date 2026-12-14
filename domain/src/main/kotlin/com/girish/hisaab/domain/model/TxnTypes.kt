package com.girish.hisaab.domain.model

enum class Direction { DEBIT, CREDIT }

enum class TxnStatus { PENDING, SUCCESS, FAILED, REVERSED }

/** How the money moved (SPEC §2). */
enum class Channel { UPI, DEBIT_CARD, CREDIT_CARD, ATM, NETBANKING, AUTOPAY, OTHER }

/** What a debit means for limits. Only [EXPENSE] counts (SPEC FR-T). */
enum class DebitType { EXPENSE, SELF_TRANSFER, INVESTMENT, CARD_BILL }

/** What a credit is. [isOffset] types can be linked to a debit and lower its spend (SPEC FR-O1). */
enum class CreditType(val isOffset: Boolean) {
    INCOME(false),
    REFUND(true),
    MONEY_BACK(true),
    REVERSAL(true),
    SELF_TRANSFER(false),
}

enum class NoteStatus { NEEDS_NOTE, NOTED, NOT_REQUIRED }

enum class TxnSource { SMS, HISTORY, RECONCILE, MANUAL }
