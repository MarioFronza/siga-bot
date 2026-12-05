package br.com.mariofronza.sigabot.application

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory
import kotlin.coroutines.CoroutineContext
import kotlin.time.Duration

private val logger = LoggerFactory.getLogger("br.com.mariofronza.sigabot.application.Workers")

/** Runs [work] now and then [delay] after each run ends, until the scope is cancelled. A failed run is logged and retried. */
fun CoroutineScope.every(delay: Duration, name: String, context: CoroutineContext, work: suspend () -> Unit): Job = launch(context) {
    while (true) {
        try {
            work()
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            logger.error("{} failed", name, e)
        }
        delay(delay)
    }
}
