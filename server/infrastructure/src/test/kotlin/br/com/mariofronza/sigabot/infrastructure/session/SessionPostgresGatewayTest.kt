package br.com.mariofronza.sigabot.infrastructure.session

import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.session.RefreshToken
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import br.com.mariofronza.sigabot.infrastructure.persistence.TestDatabase
import br.com.mariofronza.sigabot.infrastructure.user.UserPostgresGateway
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import java.time.Duration
import java.time.Instant

@Tags("IntegrationTest")
class SessionPostgresGatewayTest : FunSpec() {

    private val users = UserPostgresGateway(TestDatabase.dsl)
    private val tokens = SessionPostgresGateway(TestDatabase.dsl)
    private val now = Instant.parse("2026-11-20T12:00:00Z")

    private suspend fun student() = users.save(
        User.registerStudent(Email.of("ana@test.com"), "hash", AcademicAccount(InstitutionCode.UDESC, "l", byteArrayOf(1), "p"))
    )

    init {
        extension(RollbackEachTest)

        test("finds a refresh token by its hash") {
            val (token, raw) = RefreshToken.issue(student().id, null, now, Duration.ofDays(30))
            tokens.save(token)

            val found = tokens.findByHash(RefreshToken.hash(raw)).shouldNotBeNull()
            found.familyId shouldBe token.familyId
            found.expiresAt shouldBe token.expiresAt
            found.revokedAt.shouldBeNull()
        }

        test("revokes every token of a family") {
            val user = student()
            val (first, firstRaw) = RefreshToken.issue(user.id, null, now, Duration.ofDays(30))
            val (second, secondRaw) = RefreshToken.issue(user.id, first.familyId, now, Duration.ofDays(30))
            tokens.save(first)
            tokens.save(second)

            tokens.revokeFamily(first.familyId, now)

            tokens.findByHash(RefreshToken.hash(firstRaw)).shouldNotBeNull().isRevoked shouldBe true
            tokens.findByHash(RefreshToken.hash(secondRaw)).shouldNotBeNull().isRevoked shouldBe true
        }

        test("stores a revocation made by rotating") {
            val (token, raw) = RefreshToken.issue(student().id, null, now, Duration.ofDays(30))
            tokens.save(token)
            tokens.save(token.revoke(now))

            tokens.findByHash(RefreshToken.hash(raw)).shouldNotBeNull().revokedAt shouldBe now
        }

        test("stores a role granted to an existing user") {
            val user = student()
            users.save(user.grant(Role.ADMIN))

            users.findById(user.id).shouldNotBeNull().roles shouldBe setOf(Role.STUDENT, Role.ADMIN)
        }
    }
}
