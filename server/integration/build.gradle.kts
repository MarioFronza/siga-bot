plugins {
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":server:usecases"))
    implementation(project(":server:entity"))
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.java)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)

    testImplementation(libs.ktor.client.mock)
}
