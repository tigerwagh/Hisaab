package com.girish.hisaab.domain.sms

import com.girish.hisaab.domain.sms.hdfc.HdfcSmsParser
import com.girish.hisaab.domain.util.senderCore
import javax.inject.Inject

class ParserRegistry(private val parsers: List<BankSmsParser>) {
    @Inject
    constructor() : this(listOf(HdfcSmsParser))

    /** A sender I added to the allowlist myself has no parser of its own, so it uses the first one (HDFC). */
    fun parserFor(sender: String): BankSmsParser =
        parsers.firstOrNull { senderCore(sender) in it.senderCores } ?: parsers.first()
}
