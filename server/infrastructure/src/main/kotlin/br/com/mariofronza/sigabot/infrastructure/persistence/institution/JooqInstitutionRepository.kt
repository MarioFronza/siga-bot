package br.com.mariofronza.sigabot.infrastructure.persistence.institution

import br.com.mariofronza.sigabot.infrastructure.persistence.jdbc
import br.com.mariofronza.sigabot.domain.institution.Institution
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.INSTITUTIONS
import br.com.mariofronza.sigabot.application.identity.port.InstitutionRepository
import org.jooq.DSLContext
import org.jooq.Field
import org.jooq.impl.DSL.field
import org.jooq.impl.DSL.select

internal fun institutionKey(code: InstitutionCode): Field<Long?> =
    field(select(INSTITUTIONS.ID).from(INSTITUTIONS).where(INSTITUTIONS.CODE.eq(code.value)))

class JooqInstitutionRepository(
    private val dsl: DSLContext,
) : InstitutionRepository {

    override suspend fun findByCode(code: InstitutionCode): Institution? = jdbc {
        dsl.selectFrom(INSTITUTIONS)
            .where(INSTITUTIONS.CODE.eq(code.value))
            .fetchOne { Institution(code = InstitutionCode(it.code), name = it.name, gradeScaleMax = it.gradeScaleMax.toDouble()) }
    }
}
