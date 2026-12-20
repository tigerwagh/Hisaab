package com.girish.hisaab.domain.policy

import com.girish.hisaab.domain.builders.aDebit
import com.girish.hisaab.domain.builders.rupees
import com.girish.hisaab.domain.model.Category
import com.girish.hisaab.domain.model.TxnWithLinks
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CategoryBreakdownTest {
    private fun spent(amount: Int, category: Category?, returned: Int = 0) =
        TxnWithLinks(aDebit(amount.rupees, category = category, note = "x"), returned = returned.rupees)

    @Test
    fun of_groupsAndSortsBiggestFirst() {
        val shares = CategoryBreakdown.of(
            listOf(spent(100, Category.FOOD), spent(300, Category.TRAVEL), spent(100, Category.FOOD)),
        )

        assertThat(shares.map { it.category }).containsExactly(Category.TRAVEL, Category.FOOD).inOrder()
        assertThat(shares.map { it.amount }).containsExactly(300.rupees, 200.rupees).inOrder()
        assertThat(shares.map { it.count }).containsExactly(1, 2).inOrder()
        assertThat(shares.map { it.percent }).containsExactly(60, 40).inOrder()
    }

    @Test
    fun of_countsOnlyWhatIsLeftAfterMoneyCameBack() {
        val shares = CategoryBreakdown.of(listOf(spent(500, Category.FOOD, returned = 200), spent(80, null, 80)))

        assertThat(shares.single().amount).isEqualTo(300.rupees)
        assertThat(CategoryBreakdown.totalOf(shares)).isEqualTo(300.rupees)
    }

    @Test
    fun of_equalAmounts_followTheCategoryOrder_uncategorisedLast() {
        val shares = CategoryBreakdown.of(listOf(spent(50, null), spent(50, Category.RENT), spent(50, Category.FOOD)))

        assertThat(shares.map { it.category }).containsExactly(Category.FOOD, Category.RENT, null).inOrder()
    }

    @Test
    fun of_nothing_isEmpty() {
        assertThat(CategoryBreakdown.of(emptyList())).isEmpty()
    }
}
