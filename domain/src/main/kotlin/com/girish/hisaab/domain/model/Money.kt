package com.girish.hisaab.domain.model

/** An amount of Indian rupees, held as whole paise so nothing is ever rounded by accident. */
@JvmInline
value class Money(val paise: Long) : Comparable<Money> {
    val isPositive: Boolean get() = paise > 0

    operator fun plus(other: Money) = Money(paise + other.paise)

    operator fun minus(other: Money) = Money(paise - other.paise)

    operator fun times(factor: Int) = Money(paise * factor)

    /** 80 percent of ₹2,000 → ₹1,600 */
    fun percentOf(percent: Int) = Money(paise * percent / PERCENT)

    /** ₹1,600 of a ₹2,000 limit → 80. A zero limit counts as fully used. */
    fun asPercentOf(limit: Money): Int = if (limit.isPositive) (paise * PERCENT / limit.paise).toInt() else PERCENT

    override fun compareTo(other: Money): Int = paise.compareTo(other.paise)

    companion object {
        private const val PERCENT = 100
        const val PAISE_PER_RUPEE = 100L
        val ZERO = Money(0)

        fun ofRupees(rupees: Long) = Money(rupees * PAISE_PER_RUPEE)
    }
}

fun Iterable<Money>.total(): Money = Money(sumOf { it.paise })
