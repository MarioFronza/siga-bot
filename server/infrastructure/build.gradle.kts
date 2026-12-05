dependencies {
    implementation(project(":server:usecases"))
    implementation(project(":server:entity"))
    implementation(libs.bcrypt)
    implementation(libs.micrometer.core)
}
