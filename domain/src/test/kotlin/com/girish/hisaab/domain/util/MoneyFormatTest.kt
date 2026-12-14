package com.girish.hisaab.domain.util

import com.girish.hisaab.domain.model.Money
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MoneyFormatTest {
    @Test
    fun format_usesIndianGroupingAndDropsZeroPaise() {
        val cases = mapOf(
            0L to "₹0",
            5L to "₹0.05",
            25_050L to "₹250.50",
            99_900L to "₹999",
            100_000L to "₹1,000",
            12_345_650L to "₹1,23,456.50",
            1_000_000_000L to "₹1,00,00,000",
            -5_000L to "-₹50",
        )
        cases.forEach { (paise, text) -> assertThat(Money(paise).format()).isEqualTo(text) }
    }

    @Test
    fun formatSigned_addsPlusOnlyToPositive() {
        assertThat(Money(50_000).formatSigned()).isEqualTo("+₹500")
        assertThat(Money(0).formatSigned()).isEqualTo("₹0")
        assertThat(Money(-100).formatSigned()).isEqualTo("-₹1")
    }

    @Test
    fun toPlainString_hasNoSymbolsOrGrouping() {
        assertThat(Money(123_450).toPlainString()).isEqualTo("1234.50")
        assertThat(Money(-100_000).toPlainString()).isEqualTo("-1000")
    }
}
