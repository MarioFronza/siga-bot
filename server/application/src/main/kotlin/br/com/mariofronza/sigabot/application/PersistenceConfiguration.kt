package br.com.mariofronza.sigabot.application

import br.com.mariofronza.sigabot.persistence.JooqTransactionRunner
import br.com.mariofronza.sigabot.persistence.dslContext
import br.com.mariofronza.sigabot.persistence.enrollment.JooqEnrollmentRepository
import br.com.mariofronza.sigabot.persistence.institution.JooqInstitutionRepository
import br.com.mariofronza.sigabot.persistence.migrate
import br.com.mariofronza.sigabot.persistence.notification.JooqNotificationRepository
import br.com.mariofronza.sigabot.persistence.notification.JooqOutbox
import br.com.mariofronza.sigabot.persistence.session.JooqRefreshTokenRepository
import br.com.mariofronza.sigabot.persistence.sync.JooqSyncQueue
import br.com.mariofronza.sigabot.persistence.user.JooqUserRepository
import org.jooq.DSLContext
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import javax.sql.DataSource

@Configuration
class PersistenceConfiguration {

    @Bean
    fun dsl(dataSource: DataSource): DSLContext {
        migrate(dataSource)
        return dslContext(dataSource)
    }

    @Bean fun transactionRunner(dsl: DSLContext) = JooqTransactionRunner(dsl)
    @Bean fun userRepository(dsl: DSLContext) = JooqUserRepository(dsl)
    @Bean fun institutionRepository(dsl: DSLContext) = JooqInstitutionRepository(dsl)
    @Bean fun enrollmentRepository(dsl: DSLContext) = JooqEnrollmentRepository(dsl)
    @Bean fun notificationRepository(dsl: DSLContext) = JooqNotificationRepository(dsl)
    @Bean fun outbox(dsl: DSLContext) = JooqOutbox(dsl)
    @Bean fun refreshTokenRepository(dsl: DSLContext) = JooqRefreshTokenRepository(dsl)
    @Bean fun syncQueue(dsl: DSLContext) = JooqSyncQueue(dsl)
}
