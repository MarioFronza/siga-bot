package br.com.mariofronza.sigabot.application.user.retrieve.list

import br.com.mariofronza.sigabot.application.UseCase
import br.com.mariofronza.sigabot.domain.pagination.Pagination
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery

abstract class ListUsersUseCase : UseCase<SearchQuery, Pagination<UserListOutput>>()
