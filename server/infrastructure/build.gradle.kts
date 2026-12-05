dependencies {
    implementation(project(":server:usecases"))
    implementation(project(":server:entity"))
    implementation(kotlin("reflect"))
    implementation(libs.spring.context)
    implementation(libs.spring.security.crypto)
    implementation(libs.micrometer.core)
}
