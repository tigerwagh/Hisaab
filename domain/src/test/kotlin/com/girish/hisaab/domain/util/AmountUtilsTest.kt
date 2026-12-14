package com.girish.hisaab.domain.util

import com.girish.hisaab.domain.model.Money
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

class AmountUtilsTest {
    @Test
    fun parseAmount_everyStyle_readsPaise() {
        val cases = mapOf(
            "Rs.250.00 debited" to 25_000L,
            "Rs 1,23,456.5 paid" to 12_345_650L,
            "INR 99 spent" to 9_900L,
            "₹40 paid" to 4_000L,
            "rs.0.50 only" to 50L,
            "no amount here" to null,
            "offers 50 off" to null,
            "Rs.0.00 debited" to null,
        )
        cases.forEach { (text, paise) -> assertWithMessage(text).that(parseAmount(text)?.paise).isEqualTo(paise) }
    }

    @Test
    fun parsePlainAmount_typedNumbers_acceptsOnlyValidOnes() {
        val cases = mapOf(
            "250" to 25_000L,
            "1,234.5" to 123_450L,
            ".50" to 50L,
            "12." to 1_200L,
            "" to null,
            "0" to null,
            "1.234" to null,
            "1.2.3" to null,
            "-5" to null,
            "abc" to null,
            "9999999999999" to null,
        )
        cases.forEach { (text, paise) ->
            assertWithMessage(text).that(parsePlainAmount(text)).isEqualTo(paise?.let(::Money))
        }
    }

    @Test
    fun containsAmount_withAndWithout() {
        assertWithMessage("with").that(containsAmount("Spent Rs 40")).isTrue()
        assertWithMessage("without").that(containsAmount("Hello 40")).isFalse()
    }
}
