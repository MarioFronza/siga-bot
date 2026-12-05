dependencies {
    implementation(project(":server:entity"))
    implementation(libs.slf4j.api)
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.kotlinx.coroutines.test)
}
