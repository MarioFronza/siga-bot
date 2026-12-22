package br.com.mariofronza.sigabot.infrastructure.api

import arrow.core.left
import arrow.core.nonEmptyListOf
import arrow.core.right
import br.com.mariofronza.sigabot.application.user.create.CreateUserOutput
import br.com.mariofronza.sigabot.application.user.delete.DeleteUserCommand
import br.com.mariofronza.sigabot.application.user.retrieve.list.UserListOutput
import br.com.mariofronza.sigabot.application.user.update.credential.UpdateCredentialCommand
import br.com.mariofronza.sigabot.application.user.update.credential.UpdateCredentialOutput
import br.com.mariofronza.sigabot.domain.exceptions.AcademicAccountAlreadyRegistered
import br.com.mariofronza.sigabot.domain.exceptions.EmailAlreadyRegistered
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.exceptions.WrongPassword
import br.com.mariofronza.sigabot.domain.pagination.Pagination
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserID
import br.com.mariofronza.sigabot.domain.validation.Error
import br.com.mariofronza.sigabot.domain.validation.handler.Notification as ValidationNotification
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeEmpty
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.mockk.coEvery
import io.mockk.coVerify
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray

class UserAPITest : ApiSpec({

    test("signs a student up and points at the profile") {
        coEvery { createUser.execute(any()) } returns CreateUserOutput(UserID(externalId), Email.of("ana@test.com"), "", setOf(Role.STUDENT)).right()

        api {
            val response = client.post("/api/v1/users") { json(signUp) }

            response.status shouldBe HttpStatusCode.Created
            response.headers[HttpHeaders.Location] shouldBe "/api/v1/me"
            response.json().at("id").text() shouldBe externalId.toString()
            response.json().at("roles") shouldBe JsonArray(listOf(JsonPrimitive("STUDENT")))
        }
    }

    test("rejects an invalid sign up as a problem") {
        coEvery { createUser.execute(any()) } returns InvalidInput(
            ValidationNotification(
                nonEmptyListOf(
                    Error("email", "must be a well-formed email address"),
                    Error("password", "must not be blank"),
                    Error("cpf", "must not be blank"),
                ),
            ),
        ).left()

        api {
            val response = client.post("/api/v1/users") {
                json("""{"email":"not-an-email","password":"","sigaCredential":{"cpf":"","password":"siga"}}""")
            }

            response.status shouldBe HttpStatusCode.BadRequest
            response.isProblem()
            val body = response.json()
            body.at("detail").text() shouldBe "Invalid request content."
            body.at("instance").text() shouldBe "/api/v1/users"
            body.at("errors").jsonArray.map { it.at("field").text() } shouldContainExactlyInAnyOrder listOf("email", "password", "sigaCredential.cpf")
            body.at("errors", 0, "message").text().shouldNotBeEmpty()
        }
    }

    test("rejects a body it cannot read as a problem") {
        api {
            val response = client.post("/api/v1/users") { json("""{"email":"ana@test.com"}""") }

            response.status shouldBe HttpStatusCode.BadRequest
            response.isProblem()
        }
    }

    test("answers 409 when the email is already registered") {
        coEvery { createUser.execute(any()) } returns EmailAlreadyRegistered.left()

        api {
            val response = client.post("/api/v1/users") { json(signUp) }

            response.status shouldBe HttpStatusCode.Conflict
            response.isProblem()
            val body = response.json()
            body.at("type").text() shouldBe "urn:siga-bot:problem:email-already-registered"
            body.at("title").text() shouldBe "Conflict"
            body.at("detail").text() shouldBe "User already exists"
            body.at("field").text() shouldBe "email"
        }
    }

    test("answers 409 on the cpf field when the SIGA credential is already registered") {
        coEvery { createUser.execute(any()) } returns AcademicAccountAlreadyRegistered.left()

        api {
            val response = client.post("/api/v1/users") { json(signUp) }

            response.status shouldBe HttpStatusCode.Conflict
            response.json().at("type").text() shouldBe "urn:siga-bot:problem:siga-credential-already-registered"
            response.json().at("field").text() shouldBe "cpf"
        }
    }

    test("shows the signed in user") {
        val user = signedIn(Role.STUDENT)

        api {
            val response = client.get("/api/v1/me") { bearer(user) }

            response.status shouldBe HttpStatusCode.OK
            val body = response.json()
            body.at("id").text() shouldBe externalId.toString()
            body.at("email").text() shouldBe "ana@test.com"
            body.at("fullName").text() shouldBe "Ana Souza"
        }
    }

    test("shows the roles of the signed in user") {
        val user = signedIn(Role.STUDENT, Role.ADMIN)

        api {
            client.get("/api/v1/me") { bearer(user) }.json().at("roles").jsonArray.map { it.text() } shouldContainExactlyInAnyOrder listOf("STUDENT", "ADMIN")
        }
    }

    test("updates the SIGA credential of the signed in student") {
        val user = signedIn(Role.STUDENT)
        coEvery { updateCredential.execute(any()) } returns UpdateCredentialOutput(user.id).right()

        api {
            client.put("/api/v1/me/siga-credential") { bearer(user); json("""{"cpf":"111.111.111-11","password":"new"}""") }
                .status shouldBe HttpStatusCode.NoContent
        }

        coVerify { updateCredential.execute(UpdateCredentialCommand(user.id, "111.111.111-11", "new")) }
    }

    test("rejects a blank SIGA credential") {
        val user = signedIn(Role.STUDENT)
        coEvery { updateCredential.execute(any()) } returns InvalidInput(ValidationNotification(nonEmptyListOf(Error("cpf", "must not be blank")))).left()

        api {
            val response = client.put("/api/v1/me/siga-credential") { bearer(user); json("""{"cpf":" ","password":"new"}""") }

            response.status shouldBe HttpStatusCode.BadRequest
            response.json().at("errors", 0, "field").text() shouldBe "cpf"
        }
    }

    test("answers 409 on the cpf field when the new SIGA credential belongs to someone else") {
        val user = signedIn(Role.STUDENT)
        coEvery { updateCredential.execute(any()) } returns AcademicAccountAlreadyRegistered.left()

        api {
            val response = client.put("/api/v1/me/siga-credential") { bearer(user); json("""{"cpf":"222","password":"new"}""") }

            response.status shouldBe HttpStatusCode.Conflict
            response.json().at("field").text() shouldBe "cpf"
        }
    }

    test("deletes the signed in account") {
        val user = signedIn(Role.STUDENT)
        coEvery { deleteUser.execute(any()) } returns Unit.right()

        api {
            client.delete("/api/v1/me") { bearer(user); json("""{"password":"secret"}""") }.status shouldBe HttpStatusCode.NoContent
        }

        coVerify { deleteUser.execute(DeleteUserCommand(user.id, "secret")) }
    }

    test("answers 403 on the password field when the password is wrong") {
        val user = signedIn(Role.STUDENT)
        coEvery { deleteUser.execute(any()) } returns WrongPassword.left()

        api {
            val response = client.delete("/api/v1/me") { bearer(user); json("""{"password":"wrong"}""") }

            response.status shouldBe HttpStatusCode.Forbidden
            response.json().at("errors", 0, "field").text() shouldBe "password"
        }
    }

    test("lets admins search users a page at a time") {
        val admin = signedIn(Role.ADMIN)
        coEvery { listUsers.execute(SearchQuery(0, 20, "ana")) } returns Pagination(0, 20, 1, listOf(UserListOutput.from(admin)))

        api {
            val body = client.get("/api/v1/users?query=ana") { bearer(admin) }.json()

            body.at("content", 0, "id").text() shouldBe externalId.toString()
            body.at("content", 0, "fullName").text() shouldBe "Ana Souza"
            body.at("page", "totalElements").text() shouldBe "1"
        }
    }

    test("asks for the query when searching users") {
        val admin = signedIn(Role.ADMIN)

        api {
            client.get("/api/v1/users") { bearer(admin) }.status shouldBe HttpStatusCode.BadRequest
        }
    }

    test("forbids students from searching users") {
        val user = signedIn(Role.STUDENT)

        api {
            client.get("/api/v1/users?query=ana") { bearer(user) }.status shouldBe HttpStatusCode.Forbidden
        }
    }
})
