package com.girish.hisaab.domain.policy

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BankSimDetectorTest {
    @Test
    fun detect_mostCommonSim_tieOrNothingIsUnknown() {
        assertThat(BankSimDetector.detect(listOf(1, 1, 2, null))).isEqualTo(1)
        assertThat(BankSimDetector.detect(listOf(1, 2))).isNull()
        assertThat(BankSimDetector.detect(listOf(null, null))).isNull()
        assertThat(BankSimDetector.detect(emptyList())).isNull()
    }
}
