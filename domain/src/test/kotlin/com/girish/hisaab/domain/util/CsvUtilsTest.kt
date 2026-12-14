package com.girish.hisaab.domain.util

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CsvUtilsTest {
    @Test
    fun csvRow_quotesOnlyWhenNeeded() = assertThat(csvRow(listOf("a", "b,c", "say \"hi\"", "two\nlines", null)))
        .isEqualTo("a,\"b,c\",\"say \"\"hi\"\"\",\"two\nlines\",")

    @Test
    fun csvRow_disarmsFormulas() = assertThat(csvRow(listOf("=1+1", "@x"))).isEqualTo("'=1+1,'@x")
}
