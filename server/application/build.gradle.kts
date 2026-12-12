dependencies {
    implementation(project(":server:domain"))
    implementation(libs.slf4j.api)
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.kotlinx.coroutines.test)
}
