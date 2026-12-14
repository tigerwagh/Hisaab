package com.girish.hisaab.domain.sms

/** One bank's SMS format. A new bank is one new implementation plus test samples (ARCHITECTURE §12). */
interface BankSmsParser {
    /** Sender middle parts this parser understands, e.g. "HDFCBK". */
    val senderCores: Set<String>

    /** Raise this when templates change, so "Re-process SMS" results can be traced. */
    val version: Int

    fun parse(body: String): ParseResult
}
