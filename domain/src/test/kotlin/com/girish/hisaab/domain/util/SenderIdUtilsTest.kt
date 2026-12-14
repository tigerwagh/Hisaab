package com.girish.hisaab.domain.util

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SenderIdUtilsTest {
    @Test
    fun senderCore_dropsOperatorPrefixAndSuffix() {
        val cases = mapOf(
            "JD-HDFCBK-S" to "HDFCBK",
            "ad-hdfcbk" to "HDFCBK",
            "VM-HDFCBK-T" to "HDFCBK",
            "HDFCBK" to "HDFCBK",
            "HDFCBK-S" to "HDFCBK",
            "JDHDFCBKS" to "HDFCBK",
            "JDHDFCBK" to "HDFCBK",
            "+919800000000" to "+919800000000",
            "" to "",
            "--" to "",
        )
        cases.forEach { (sender, core) -> assertThat(senderCore(sender)).isEqualTo(core) }
    }

    @Test
    fun isAllowlisted_comparesOnlyTheMiddlePart() {
        val allowlist = setOf("HDFCBK", "jd-testbk-s")
        assertThat(isAllowlisted("JD-HDFCBK-S", allowlist)).isTrue()
        assertThat(isAllowlisted("AX-TESTBK", allowlist)).isTrue()
        assertThat(isAllowlisted("JD-ICICIB-S", allowlist)).isFalse()
        assertThat(isAllowlisted("", setOf(""))).isFalse()
    }
}
