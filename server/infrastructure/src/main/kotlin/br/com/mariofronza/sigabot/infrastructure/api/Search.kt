package br.com.mariofronza.sigabot.infrastructure.api

import br.com.mariofronza.sigabot.domain.pagination.SearchQuery

private const val DEFAULT_PAGE_SIZE = 20
private const val MAX_PAGE_SIZE = 100

fun searchOf(page: Int?, size: Int?, terms: String = "") = SearchQuery(
    page = (page ?: 0).coerceAtLeast(0),
    perPage = size?.takeIf { it > 0 }?.coerceAtMost(MAX_PAGE_SIZE) ?: DEFAULT_PAGE_SIZE,
    terms = terms,
)
