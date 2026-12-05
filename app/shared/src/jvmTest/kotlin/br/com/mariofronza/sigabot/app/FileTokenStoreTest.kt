package br.com.mariofronza.sigabot.app

import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions

class FileTokenStoreTest : FunSpec({
    test("keeps the session in a file only its owner can read") {
        val file = tempdir().toPath().resolve("siga-bot/session.json")
        val store = FileTokenStore(file)

        store.save(session)

        FileTokenStore(file).load() shouldBe session
        PosixFilePermissions.toString(Files.getPosixFilePermissions(file)) shouldBe "rw-------"
        PosixFilePermissions.toString(Files.getPosixFilePermissions(file.parent)) shouldBe "rwx------"
    }

    test("forgets the session on clear") {
        val store = FileTokenStore(tempdir().toPath().resolve("session.json"))
        store.save(session)

        store.clear()

        store.load().shouldBeNull()
    }
})
