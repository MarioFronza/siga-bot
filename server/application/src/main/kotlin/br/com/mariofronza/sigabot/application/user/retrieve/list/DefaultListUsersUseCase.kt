package br.com.mariofronza.sigabot.application.user.retrieve.list

import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.domain.user.UserGateway

class DefaultListUsersUseCase(private val users: UserGateway) : ListUsersUseCase() {

    override suspend fun execute(input: SearchQuery) = users.search(input.copy(terms = input.terms.trim())).map(UserListOutput::from)
}
