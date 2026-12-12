package br.com.mariofronza.sigabot.infrastructure

import arrow.continuations.SuspendApp
import arrow.fx.coroutines.resourceScope
import br.com.mariofronza.sigabot.infrastructure.configuration.properties.Settings
import br.com.mariofronza.sigabot.infrastructure.configuration.start

fun main() = SuspendApp {
    val settings = Settings.from(System.getenv())
    resourceScope { start(settings) }
}
