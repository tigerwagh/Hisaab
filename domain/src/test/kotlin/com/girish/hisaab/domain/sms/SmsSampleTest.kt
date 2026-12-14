package com.girish.hisaab.domain.sms

import com.girish.hisaab.domain.model.TxnStatus
import com.girish.hisaab.domain.sms.hdfc.HdfcSmsParser
import com.google.common.truth.Expect
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.format.DateTimeFormatter

/** Runs every sample in src/test/resources/sms. Adding a sample needs no new code (CODING-STANDARDS §10). */
class SmsSampleTest {
    @get:Rule
    val expect: Expect = Expect.create()

    private val root = File(checkNotNull(javaClass.getResource("/sms/hdfc")).toURI())

    @Test
    fun parse_everySample_matchesExpectedJson() {
        val samples = root.walk().filter { it.extension == "txt" }.toList()
        expect.withMessage("samples found").that(samples.size).isAtLeast(MIN_SAMPLES)
        samples.forEach { file ->
            val expectedFile = File(file.parentFile, "${file.nameWithoutExtension}.expected.json")
            val expected = Json.parseToJsonElement(expectedFile.readText()).jsonObject
            val actual = describe(file.readText(), expected)
            expect.withMessage("${file.parentFile.name}/${file.name}").that(actual).isEqualTo(expected.asStrings())
        }
    }

    private fun JsonObject.asStrings(): Map<String, String?> = mapValues { it.value.jsonPrimitive.content }

    /** The fields named in the JSON are compared; payee, RRN and last 4 are compared even when the JSON omits them. */
    private fun describe(body: String, expected: JsonObject): Map<String, String?> {
        if (NoiseFilter.isNoise(body)) return mapOf("result" to "NOISE")
        val parsed = (HdfcSmsParser.parse(body) as? ParseResult.Parsed)?.sms ?: return mapOf("result" to "UNREADABLE")
        val date = parsed.date?.let { if (it.hasTime) withSeconds(it) else it.value.toLocalDate().toString() }
        val always = mapOf(
            "result" to "PARSED",
            "type" to parsed.type.name,
            "amountPaise" to parsed.amount.paise.toString(),
            "channel" to parsed.channel.name,
            "payeeName" to parsed.payeeName,
            "payeeVpa" to parsed.payeeVpa,
            "last4" to parsed.last4,
            "rrn" to parsed.rrn,
            "date" to date,
            "status" to parsed.status.name.takeIf { parsed.status != TxnStatus.SUCCESS },
        ).filterValues { it != null }
        val onlyIfAsked = mapOf(
            "creditType" to parsed.creditType?.name,
            "debitType" to parsed.debitType?.name,
        ).filterKeys { it in expected }
        return always + onlyIfAsked
    }

    private fun withSeconds(date: SmsDate) =
        date.value.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"))

    private companion object {
        const val MIN_SAMPLES = 40
    }
}
