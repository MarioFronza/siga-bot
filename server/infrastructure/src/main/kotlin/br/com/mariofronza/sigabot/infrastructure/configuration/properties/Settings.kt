package br.com.mariofronza.sigabot.infrastructure.configuration.properties

import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.infrastructure.notification.onesignal.OneSignalService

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
    val smtp: Smtp? = null,
    val publicUrl: String? = null,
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
                smtp = optional("SMTP_HOST")?.let { host ->
                    check(optional("PUBLIC_URL") != null) { "PUBLIC_URL is required with SMTP_HOST, to build the reset link" }
                    Smtp(
                        host = host,
                        port = optional("SMTP_PORT")?.toInt() ?: DEFAULT_SMTP_PORT,
                        username = optional("SMTP_USERNAME"),
                        password = optional("SMTP_PASSWORD"),
                        from = checkNotNull(optional("SMTP_FROM")) { "SMTP_FROM is required with SMTP_HOST" },
                    )
                },
                publicUrl = optional("PUBLIC_URL"),
            )
        }

        private const val DEFAULT_PORT = 8080
        private const val DEFAULT_RATE_LIMIT = 10
        private const val DEFAULT_SMTP_PORT = 587
    }
}

data class Smtp(
    val host: String,
    val port: Int,
    val username: String?,
    val password: String?,
    val from: String,
) {
    override fun toString() = "Smtp(host=$host, port=$port, username=$username, from=$from)"
}
