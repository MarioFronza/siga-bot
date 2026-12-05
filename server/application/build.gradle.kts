plugins {
    application
}

application {
    mainClass.set("br.com.mariofronza.sigabot.application.BootKt")
    applicationDefaultJvmArgs = listOf("-Duser.timezone=UTC", "-XX:MaxRAMPercentage=75")
}

dependencies {
    implementation(project(":server:entity"))
    implementation(project(":server:http"))
    implementation(project(":server:persistence"))
    implementation(project(":server:extraction"))
    implementation(project(":server:usecases"))
    implementation(project(":server:integration"))
    implementation(project(":server:infrastructure"))
    implementation(kotlin("reflect"))
    implementation(libs.spring.boot.starter)
    implementation(libs.spring.boot.starter.jdbc)
    runtimeOnly(libs.spring.boot.starter.actuator)
    runtimeOnly(libs.micrometer.prometheus)

    testImplementation(libs.konsist)
}
