package com.girish.hisaab.domain.model

/**
 * What a payment was spent on (SPEC FR-K1). A fixed list, stored by name, so the order here is the order shown.
 * [OTHERS] stays last.
 */
enum class Category { FOOD, DRINKS, TRAVEL, GROCERIES, SHOPPING, RENT, ENTERTAINMENT, OTHERS }
