package br.com.mariofronza.sigabot.infrastructure.services.crypto

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith

class BCryptPasswordHasherTest : FunSpec({

    val hasher = BCryptPasswordHasher()

    test("writes hashes in the format Spring Security wrote") {
        hasher.hash("app-password") shouldStartWith "\$2a\$10\$"
    }

    test("accepts the password a hash was made from and nothing else") {
        val hash = hasher.hash("app-password")

        hasher.matches("app-password", hash) shouldBe true
        hasher.matches("wrong", hash) shouldBe false
    }
})
