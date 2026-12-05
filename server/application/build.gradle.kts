plugins {
    application
}

application {
    mainClass.set("br.com.mariofronza.sigabot.application.BootKt")
    applicationDefaultJvmArgs = listOf(
        "-Duser.timezone=UTC",
        "-XX:MaxRAMPercentage=75",
        // SuspendApp handles SIGTERM, so Ktor's own shutdown hook would only race it.
        "-Dio.ktor.server.engine.ShutdownHook=false",
        "--enable-native-access=ALL-UNNAMED",
    )
}

dependencies {
    implementation(project(":server:entity"))
    implementation(project(":server:http"))
    implementation(project(":server:persistence"))
    implementation(project(":server:extraction"))
    implementation(project(":server:usecases"))
    implementation(project(":server:integration"))
    implementation(project(":server:infrastructure"))
    implementation(libs.ktor.server.netty)
    implementation(libs.suspendapp)
    implementation(libs.suspendapp.ktor)
    implementation(libs.arrow.fx.coroutines)
    implementation(libs.micrometer.prometheus)
    runtimeOnly(libs.logback.classic)

    testImplementation(libs.konsist)
    testImplementation(libs.kotlinx.coroutines.test)
}
