package br.com.mariofronza.sigabot.domain.events

fun interface DomainEventPublisher {

    suspend fun publish(event: DomainEvent)
}
