package br.com.mariofronza.sigabot.infrastructure.institution

import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import br.com.mariofronza.sigabot.infrastructure.persistence.TestDatabase
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

@Tags("IntegrationTest")
class InstitutionPostgresGatewayTest : FunSpec() {

    private val institutions = InstitutionPostgresGateway(TestDatabase.dsl)
    private val udesc = InstitutionCode.UDESC

    init {
        extension(RollbackEachTest)

        test("finds the seeded institution by its code") {
            institutions.findByCode(udesc).shouldNotBeNull().gradeScaleMax shouldBe 10.0
        }
    }
}
