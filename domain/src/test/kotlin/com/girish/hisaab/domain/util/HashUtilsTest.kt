package com.girish.hisaab.domain.util

import com.girish.hisaab.domain.fakes.ist
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class HashUtilsTest {
    @Test
    fun sha256_knownValue() = assertThat(sha256("abc"))
        .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad")

    @Test
    fun smsIdentityHash_changesWithEachPart() {
        val at = ist("2026-12-12T14:30")
        val hashes = setOf(
            smsIdentityHash("HDFCBK", "a", at),
            smsIdentityHash("HDFCBK", "b", at),
            smsIdentityHash("OTHER", "a", at),
            smsIdentityHash("HDFCBK", "a", at.plusMillis(1)),
        )
        assertThat(hashes).hasSize(4)
        assertThat(smsIdentityHash("HDFCBK", "a", at)).isIn(hashes)
    }
}
