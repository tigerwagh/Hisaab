package com.girish.hisaab.data.export

import com.girish.hisaab.domain.builders.aDebit
import com.girish.hisaab.domain.builders.rupees
import com.girish.hisaab.domain.fakes.FakeClock
import com.girish.hisaab.domain.fakes.FakeTxnRepository
import com.girish.hisaab.domain.model.Category
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class TxnExporterTest {
    private val txns = FakeTxnRepository()
    private val exporter = TxnExporter(txns, FakeClock())

    @Test
    fun csv_hasHeaderAndQuotedNote() = runTest {
        txns.insert(aDebit(1250.rupees, note = "dinner, dessert", category = Category.FOOD))
        val lines = exporter.export(ExportFormat.CSV).trim().split("\r\n")
        assertThat(lines[0]).startsWith("id,date,direction")
        assertThat(lines[1])
            .isEqualTo(
                "1,2026-12-12T14:00:00+05:30,DEBIT,EXPENSE,SUCCESS,UPI,1250,SWIGGY,,,,\"dinner, dessert\",FOOD,,SMS",
            )
    }

    @Test
    fun json_isAList() = runTest {
        txns.insert(aDebit())
        assertThat(exporter.export(ExportFormat.JSON)).contains("\"payee\": \"SWIGGY\"")
    }
}
