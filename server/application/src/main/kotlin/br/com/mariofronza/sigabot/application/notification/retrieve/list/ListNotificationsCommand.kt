package br.com.mariofronza.sigabot.application.notification.retrieve.list

import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.domain.user.UserID

data class ListNotificationsCommand(val recipientId: UserID, val query: SearchQuery)
