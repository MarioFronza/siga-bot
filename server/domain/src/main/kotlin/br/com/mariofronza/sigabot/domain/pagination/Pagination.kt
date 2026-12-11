package br.com.mariofronza.sigabot.domain.pagination

data class Pagination<T>(val currentPage: Int, val perPage: Int, val total: Long, val items: List<T>) {

    fun <R> map(transform: (T) -> R) = Pagination(currentPage, perPage, total, items.map(transform))
}
