@file:OptIn(ExperimentalCoroutinesApi::class)

package br.com.mariofronza.sigabot.infrastructure.configuration

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.time.Duration.Companion.seconds

class WorkersTest : FunSpec({

    test("runs right away and again after each delay, even after a failed run") {
        runTest {
            var runs = 0
            val worker = every(5.seconds, "test", StandardTestDispatcher(testScheduler)) {
                runs++
                if (runs == 1) error("SIGA is down")
            }

            runCurrent()
            runs shouldBe 1
            advanceTimeBy(5.seconds)
            runCurrent()
            runs shouldBe 2

            worker.cancel()
            advanceTimeBy(60.seconds)
            runs shouldBe 2
        }
    }
})
