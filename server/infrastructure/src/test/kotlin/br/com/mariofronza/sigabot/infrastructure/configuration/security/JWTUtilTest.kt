package br.com.mariofronza.sigabot.infrastructure.configuration.security

import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.User
import com.auth0.jwt.exceptions.JWTVerificationException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class JWTUtilTest : FunSpec({

    val jwtUtil = JWTUtil("test-secret-test-secret-test-secret-0123")
    val user = User(isActive = true, email = Email.of("student@test.com"), passwordHash = "hash", roles = setOf(Role.STUDENT), academicAccounts = emptyList())

    test("reads back the subject and roles of an access token it issued") {
        val token = jwtUtil.decodeAccessToken(jwtUtil.generateAccessToken(user))

        token.subject shouldBe "student@test.com"
        token.getClaim("roles").asList(String::class.java) shouldBe listOf("STUDENT")
    }

    test("rejects an access token signed with another secret") {
        val other = JWTUtil("another-secret-another-secret-0123456")

        shouldThrow<JWTVerificationException> { jwtUtil.decodeAccessToken(other.generateAccessToken(user)) }
    }

    test("refuses a secret shorter than 32 bytes") {
        shouldThrow<IllegalArgumentException> { JWTUtil("short") }
    }
})
