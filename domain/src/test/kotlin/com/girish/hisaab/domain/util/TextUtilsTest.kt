package com.girish.hisaab.domain.util

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TextUtilsTest {
    @Test
    fun collapseSpaces_joinsLines() = assertThat(collapseSpaces("  Rahul \n  S ")).isEqualTo("Rahul S")

    @Test
    fun normalisePayee_ignoresCaseAndPunctuation() =
        assertThat(normalisePayee("Swiggy  Ltd.")).isEqualTo(normalisePayee("SWIGGY LTD"))

    @Test
    fun normaliseVpa_lowercases() = assertThat(normaliseVpa(" Test@OKHDFC ")).isEqualTo("test@okhdfc")

    @Test
    fun cleanPayee_trimsPunctuation_blankIsNull() {
        assertThat(cleanPayee(" .SWIGGY, ")).isEqualTo("SWIGGY")
        assertThat(cleanPayee(" .- ")).isNull()
    }
}
