package com.girish.hisaab.domain.policy

import com.girish.hisaab.domain.model.CategorySpend
import com.girish.hisaab.domain.model.Money
import com.girish.hisaab.domain.model.TxnWithLinks
import com.girish.hisaab.domain.model.total

/** Splits countable spend by category (SPEC FR-I3). Pure: it only adds up what it is given. */
object CategoryBreakdown {
    /**
     * Each payment adds what it still counts for after money came back (SPEC §6 rule 1), so the shares always add
     * up to the same total as Home. Fully returned payments add nothing and aren't counted.
     */
    fun of(items: List<TxnWithLinks>): List<CategorySpend> {
        val counted = items.filter { it.countable.isPositive }
        val total = counted.map { it.countable }.total()
        return counted.groupBy { it.txn.category }
            .map { (category, group) ->
                val amount = group.map { it.countable }.total()
                CategorySpend(category, amount, group.size, amount.asPercentOf(total))
            }
            .sortedWith(BIGGEST_FIRST)
    }

    /** Ties follow the category order, with "Uncategorised" last. */
    private val BIGGEST_FIRST =
        compareByDescending<CategorySpend> { it.amount }.thenBy { it.category?.ordinal ?: Int.MAX_VALUE }

    fun totalOf(categories: List<CategorySpend>): Money = categories.map { it.amount }.total()
}
