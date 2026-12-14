package com.girish.hisaab.feature.linkoffset

import com.girish.hisaab.domain.model.Txn

data class LinkOffsetUiState(
    val credit: Txn? = null,
    val candidates: List<Txn> = emptyList(),
    val isLoading: Boolean = true,
)
