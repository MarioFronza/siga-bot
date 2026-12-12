package br.com.mariofronza.sigabot.infrastructure.persistence

import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import org.flywaydb.core.Flyway

@Tags("IntegrationTest")
class SchemaTest : FunSpec() {

    private val flyway = Flyway.configure().dataSource(TestDatabase.dataSource).load()

    init {
        extension(RollbackEachTest)

        test("migrations apply") {
            flyway.info().pending().size shouldBe 0
        }
    }
}
