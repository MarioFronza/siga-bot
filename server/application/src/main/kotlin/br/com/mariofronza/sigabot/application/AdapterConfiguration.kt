package br.com.mariofronza.sigabot.application

import br.com.mariofronza.sigabot.extraction.udescSiga
import br.com.mariofronza.sigabot.integration.data.remove.onesignal.OneSignalService
import br.com.mariofronza.sigabot.integration.notification.OnePushNotificationService
import br.com.mariofronza.sigabot.usecases.academic.port.AcademicSystem
import br.com.mariofronza.sigabot.usecases.notification.port.PushSender
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class AdapterConfiguration {

    @Bean
    fun udescAcademicSystem(): AcademicSystem = udescSiga()

    @Bean
    fun pushSender(
        @Value("\${onesignal.apiKey}") apiKey: String,
        @Value("\${onesignal.base-url:${OneSignalService.BASE_URL}}") baseUrl: String,
    ): PushSender = OnePushNotificationService(OneSignalService(apiKey, baseUrl))
}
