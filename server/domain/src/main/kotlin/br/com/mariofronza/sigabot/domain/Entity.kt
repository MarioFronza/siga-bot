package br.com.mariofronza.sigabot.domain

import br.com.mariofronza.sigabot.domain.events.DomainEvent
import br.com.mariofronza.sigabot.domain.events.DomainEventPublisher

abstract class Entity<ID : Identifier> {

    abstract val id: ID

    private val events = mutableListOf<DomainEvent>()

    val domainEvents: List<DomainEvent> get() = events.toList()

    protected fun registerEvent(event: DomainEvent) {
        events += event
    }

    suspend fun publishDomainEvents(publisher: DomainEventPublisher) {
        events.forEach { publisher.publish(it) }
        events.clear()
    }

    final override fun equals(other: Any?) = other is Entity<*> && other::class == this::class && other.id == id

    final override fun hashCode() = id.hashCode()
}
