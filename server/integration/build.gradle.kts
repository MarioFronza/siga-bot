dependencies {
    implementation(project(":server:usecases"))
    implementation(project(":server:entity"))
    implementation(kotlin("reflect"))
    implementation(libs.spring.context)
    implementation(libs.retrofit)
    implementation(libs.retrofit.jackson)

    testImplementation(libs.okhttp.mockwebserver)
}
