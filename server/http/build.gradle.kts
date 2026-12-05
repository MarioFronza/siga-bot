dependencies {
    implementation(project(":server:usecases"))
    implementation(project(":server:entity"))
    implementation(kotlin("reflect"))
    implementation(libs.spring.boot.starter.webmvc)
    implementation(libs.spring.boot.starter.security)
    implementation(libs.spring.boot.starter.validation)
    implementation(libs.spring.boot.data.commons)
    implementation(libs.jackson.module.kotlin)
    implementation(libs.java.jwt)
    implementation(libs.springdoc.webmvc.api)

    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.kotest.spring)
}
