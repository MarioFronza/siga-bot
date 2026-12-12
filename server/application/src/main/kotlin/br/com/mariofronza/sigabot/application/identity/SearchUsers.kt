package br.com.mariofronza.sigabot.application.identity

import br.com.mariofronza.sigabot.application.identity.port.UserRepository
import br.com.mariofronza.sigabot.domain.pagination.Pagination
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.domain.user.User

class SearchUsers(private val users: UserRepository) {

    suspend operator fun invoke(query: SearchQuery): Pagination<User> = users.search(query.copy(terms = query.terms.trim()))
}
