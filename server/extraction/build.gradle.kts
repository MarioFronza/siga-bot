dependencies {
    implementation(project(":server:usecases"))
    implementation(project(":server:entity"))
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.java)
    implementation(libs.ktor.client.encoding)
    implementation(libs.jsoup)
    compileOnly(libs.jspecify)

    testImplementation(libs.ktor.client.mock)
}
