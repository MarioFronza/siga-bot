package br.com.mariofronza.sigabot.application

import br.com.mariofronza.sigabot.extraction.udescSiga
import br.com.mariofronza.sigabot.usecases.academic.port.AcademicSystem
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class AdapterConfiguration {

    @Bean
    fun udescAcademicSystem(): AcademicSystem = udescSiga()
}
