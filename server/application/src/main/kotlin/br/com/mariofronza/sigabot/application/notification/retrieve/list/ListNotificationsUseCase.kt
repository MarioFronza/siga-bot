package br.com.mariofronza.sigabot.application.notification.retrieve.list

import br.com.mariofronza.sigabot.application.UseCase
import br.com.mariofronza.sigabot.domain.pagination.Pagination

abstract class ListNotificationsUseCase : UseCase<ListNotificationsCommand, Pagination<NotificationListOutput>>()
