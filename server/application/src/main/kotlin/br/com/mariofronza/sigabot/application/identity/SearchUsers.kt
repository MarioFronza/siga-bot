package br.com.mariofronza.sigabot.application.identity

import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.application.identity.port.UserRepository
import br.com.mariofronza.sigabot.application.shared.Page
import br.com.mariofronza.sigabot.application.shared.PageRequest

class SearchUsers(private val users: UserRepository) {

    suspend operator fun invoke(query: String, request: PageRequest): Page<User> = users.search(query.trim(), request)
}
