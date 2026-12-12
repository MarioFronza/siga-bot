package br.com.mariofronza.sigabot.infrastructure.configuration.security

import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.User
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlin.io.encoding.Base64

class JWTUtilTest : FunSpec({

    val secret = "test-secret-test-secret-test-secret-0123"
    val now = Instant.parse("2026-12-12T10:00:00Z")
    val jwtUtil = JWTUtil(secret, Clock.fixed(now, ZoneOffset.UTC))
    val user = User(isActive = true, email = Email.of("student@test.com"), passwordHash = "hash", roles = setOf(Role.STUDENT), academicAccounts = emptyList())

    test("reads back the subject and roles of an access token it issued") {
        val token = jwtUtil.decodeAccessToken(jwtUtil.generateAccessToken(user)).shouldNotBeNull()

        token.sub shouldBe "student@test.com"
        token.roles shouldBe listOf("STUDENT")
    }

    test("issues a standard HS256 token") {
        val header = jwtUtil.generateAccessToken(user).substringBefore('.')

        Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).decode(header).decodeToString() shouldBe """{"alg":"HS256","typ":"JWT"}"""
    }

    test("rejects an access token signed with another secret") {
        val other = JWTUtil("another-secret-another-secret-0123456")

        jwtUtil.decodeAccessToken(other.generateAccessToken(user)).shouldBeNull()
    }

    test("rejects an expired access token") {
        val past = JWTUtil(secret, Clock.fixed(now.minus(Duration.ofMinutes(11)), ZoneOffset.UTC))

        jwtUtil.decodeAccessToken(past.generateAccessToken(user)).shouldBeNull()
    }

    test("rejects an access token whose payload was tampered with") {
        val (header, _, signature) = jwtUtil.generateAccessToken(user).split('.')
        val forged = jwtUtil.generateAccessToken(user.copy(email = Email.of("admin@test.com"))).split('.')[1]

        jwtUtil.decodeAccessToken("$header.$forged.${signature.reversed()}").shouldBeNull()
        jwtUtil.decodeAccessToken("$header.$forged.$signature").shouldBeNull()
    }

    test("rejects malformed tokens") {
        listOf("invalid", "a.b", "a.b.c", "..", "").forEach { jwtUtil.decodeAccessToken(it).shouldBeNull() }
    }

    test("refuses a secret shorter than 32 bytes") {
        shouldThrow<IllegalArgumentException> { JWTUtil("short") }
    }
})
