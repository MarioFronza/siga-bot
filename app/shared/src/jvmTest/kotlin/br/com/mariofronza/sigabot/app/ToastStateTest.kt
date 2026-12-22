package br.com.mariofronza.sigabot.app

import br.com.mariofronza.sigabot.app.design.Tone
import br.com.mariofronza.sigabot.app.design.ToastState
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

class ToastStateTest : FunSpec({

    test("a new toast replaces the current one") {
        val toasts = ToastState()
        toasts.show("Falha de conexão com o servidor", Tone.Error)

        toasts.show("2 períodos sincronizados", Tone.Success)

        toasts.current?.message shouldBe "2 períodos sincronizados"
    }

    test("dismissing a toast that was already replaced keeps the new one") {
        val toasts = ToastState()
        val old = toasts.show("Buscando 2026/2 no SIGA", Tone.Info, progress = true)
        toasts.show("O SIGA está fora do ar", Tone.Error)

        toasts.dismiss(old)

        toasts.current?.message shouldBe "O SIGA está fora do ar"
    }

    test("dismissing the current toast hides it") {
        val toasts = ToastState()
        val shown = toasts.show("Sessão expirada. Entre novamente", Tone.Info)

        toasts.dismiss(shown)

        toasts.current.shouldBeNull()
    }
})
