plugins {
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":server:usecases"))
    implementation(project(":server:entity"))
    api(project(":shared:api"))
    api(libs.ktor.server.core)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.ktor.server.resources)
    implementation(libs.ktor.server.status.pages)
    implementation(libs.ktor.server.auth)
    implementation(libs.ktor.server.auth.jwt)
    implementation(libs.ktor.server.rate.limit)
    implementation(libs.ktor.server.forwarded.header)
    implementation(libs.ktor.server.metrics.micrometer)
    api(libs.micrometer.prometheus)
    implementation(libs.java.jwt)

    testImplementation(libs.ktor.server.test.host)
}
