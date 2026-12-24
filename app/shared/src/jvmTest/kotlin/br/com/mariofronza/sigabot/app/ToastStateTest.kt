package br.com.mariofronza.sigabot.app

import br.com.mariofronza.sigabot.app.design.ToastAction
import br.com.mariofronza.sigabot.app.design.ToastState
import br.com.mariofronza.sigabot.app.design.Tone
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class ToastStateTest : FunSpec({

    test("a new toast replaces the current one") {
        runTest {
            val toasts = ToastState(backgroundScope)
            toasts.show("Falha de conexão com o servidor", Tone.Error)

            toasts.show("Notas atualizadas", Tone.Success)

            toasts.current?.message shouldBe "Notas atualizadas"
        }
    }

    test("dismissing a toast that was already replaced keeps the new one") {
        runTest {
            val toasts = ToastState(backgroundScope)
            val old = toasts.show("Notas atualizadas", Tone.Success)
            toasts.show("O SIGA está fora do ar", Tone.Error)

            toasts.dismiss(old)

            toasts.current?.message shouldBe "O SIGA está fora do ar"
        }
    }

    test("dismissing the current toast hides it") {
        runTest {
            val toasts = ToastState(backgroundScope)
            val shown = toasts.show("Sessão expirada. Entre novamente", Tone.Info)

            toasts.dismiss(shown)

            toasts.current.shouldBeNull()
        }
    }

    test("hides a toast without an action after four seconds") {
        runTest {
            val toasts = ToastState(backgroundScope)
            toasts.show("Notas atualizadas", Tone.Success)

            advanceTimeBy(4.seconds - 1.milliseconds)
            toasts.current.shouldNotBeNull()
            advanceTimeBy(2.milliseconds)
            toasts.current.shouldBeNull()
        }
    }

    test("keeps a toast with an action until it is dismissed") {
        runTest {
            val toasts = ToastState(backgroundScope)
            toasts.show("O SIGA está fora do ar", Tone.Error, ToastAction("Tentar de novo") {})

            advanceTimeBy(60.seconds)

            toasts.current.shouldNotBeNull()
        }
    }

    test("gives a toast that replaces another its own four seconds") {
        runTest {
            val toasts = ToastState(backgroundScope)
            toasts.show("Credenciais salvas", Tone.Success)
            advanceTimeBy(3.seconds)

            toasts.show("Notas atualizadas", Tone.Success)
            advanceTimeBy(2.seconds)

            toasts.current?.message shouldBe "Notas atualizadas"
        }
    }

    test("holds a toast while the pointer rests on it, then gives it four seconds again") {
        runTest {
            val toasts = ToastState(backgroundScope)
            val shown = toasts.show("Notas atualizadas", Tone.Success)
            advanceTimeBy(3.seconds)

            toasts.hold(shown)
            advanceTimeBy(30.seconds)
            toasts.current.shouldNotBeNull()

            toasts.release(shown)
            advanceTimeBy(4.seconds - 1.milliseconds)
            toasts.current.shouldNotBeNull()
            advanceTimeBy(2.milliseconds)
            runCurrent()
            toasts.current.shouldBeNull()
        }
    }
})
