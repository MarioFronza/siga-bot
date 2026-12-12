package br.com.mariofronza.sigabot.infrastructure.api

import br.com.mariofronza.sigabot.api.Page
import br.com.mariofronza.sigabot.domain.pagination.Pagination

fun <T, R> Pagination<T>.toApi(transform: (T) -> R) = Page(
    content = items.map(transform),
    page = Page.Metadata(
        size = perPage,
        number = currentPage,
        totalElements = total,
        totalPages = ((total + perPage - 1) / perPage).toInt(),
    ),
)
