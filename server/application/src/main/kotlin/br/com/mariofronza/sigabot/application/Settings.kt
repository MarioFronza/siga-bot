package br.com.mariofronza.sigabot.application

import br.com.mariofronza.sigabot.entity.term.AcademicPeriod
import br.com.mariofronza.sigabot.entity.user.Email
import br.com.mariofronza.sigabot.integration.data.remove.onesignal.OneSignalService

/** Everything the server reads from its environment, with the same variable names the Spring app used. */
data class Settings(
    val datasourceUrl: String,
    val datasourceUsername: String,
    val datasourcePassword: String,
    val jwtSecret: String,
    val secretKey: String,
    val oneSignalApiKey: String,
    val oneSignalBaseUrl: String,
    val adminEmails: Set<Email>,
    val sigaPeriod: AcademicPeriod?,
    val port: Int,
    val rateLimitPerMinute: Int,
) {
    companion object {
        fun from(environment: Map<String, String>): Settings {
            requireEnvironment(environment)
            fun required(name: String) = environment.getValue(name)
            fun optional(name: String) = environment[name]?.takeIf(String::isNotBlank)
            val year = optional("SIGA_YEAR")?.toInt()
            val term = optional("SIGA_TERM")?.toInt()
            return Settings(
                datasourceUrl = required("DATASOURCE_URL"),
                datasourceUsername = required("DATASOURCE_USERNAME"),
                datasourcePassword = required("DATASOURCE_PASSWORD"),
                jwtSecret = required("JWT_SECRET"),
                secretKey = required("SECRETKEY"),
                oneSignalApiKey = required("ONESIGNAL_APIKEY"),
                oneSignalBaseUrl = optional("ONESIGNAL_BASEURL") ?: OneSignalService.BASE_URL,
                adminEmails = optional("ADMIN_EMAILS").orEmpty().split(",").map(String::trim).filter(String::isNotEmpty).map(Email::of).toSet(),
                sigaPeriod = if (year != null && term != null) AcademicPeriod(year, term) else null,
                port = optional("SERVER_PORT")?.toInt() ?: DEFAULT_PORT,
                rateLimitPerMinute = optional("SECURITY_RATELIMIT_PERMINUTE")?.toInt() ?: DEFAULT_RATE_LIMIT,
            )
        }

        private const val DEFAULT_PORT = 8080
        private const val DEFAULT_RATE_LIMIT = 10
    }
}
