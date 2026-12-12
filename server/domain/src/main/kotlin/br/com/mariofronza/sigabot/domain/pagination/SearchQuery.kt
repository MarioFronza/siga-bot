package br.com.mariofronza.sigabot.domain.pagination

data class SearchQuery(val page: Int, val perPage: Int, val terms: String = "") {

    init {
        require(page >= 0) { "Page number $page cannot be negative" }
        require(perPage > 0) { "Page size $perPage must be positive" }
    }

    val offset: Long get() = page.toLong() * perPage
}
