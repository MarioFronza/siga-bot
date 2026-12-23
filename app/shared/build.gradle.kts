import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

val apiUrl = providers.gradleProperty("apiUrl")

val generateAppConfig by tasks.registering {
    val url = apiUrl.orElse("")
    val output = layout.buildDirectory.dir("generated/appConfig/kotlin")
    inputs.property("apiUrl", url)
    outputs.dir(output)
    doLast {
        val configured = url.get().takeIf(String::isNotBlank)?.let { "\"$it\"" } ?: "null"
        val file = output.get().file("br/com/mariofronza/sigabot/app/AppConfig.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            |package br.com.mariofronza.sigabot.app
            |
            |internal val configuredApiUrl: String? = $configured
            |""".trimMargin()
        )
    }
}

kotlin {
    jvmToolchain(17)

    android {
        namespace = "br.com.mariofronza.sigabot.app.shared"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions { jvmTarget = JvmTarget.JVM_17 }
    }

    jvm()

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs { browser() }

    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(generateAppConfig)
            dependencies {
                api(project(":shared:api"))
                implementation(libs.compose.runtime)
                implementation(libs.compose.foundation)
                implementation(libs.compose.ui)
                implementation(libs.compose.material3)
                implementation(libs.compose.components.resources)
                implementation(libs.androidx.lifecycle.viewmodel.compose)
                implementation(libs.androidx.lifecycle.runtime.compose)
                implementation(libs.androidx.navigation.compose)
                implementation(libs.androidx.navigationevent.compose)
                implementation(libs.kotlinx.datetime)
            }
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.cio)
        }
        jvmMain.dependencies {
            implementation(libs.ktor.client.cio)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        wasmJsMain.dependencies {
            implementation(libs.ktor.client.js)
        }
        jvmTest.dependencies {
            implementation(libs.kotest.assertions.core)
            implementation(libs.kotest.runner)
            implementation(libs.ktor.client.mock)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

compose.resources {
    packageOfResClass = "br.com.mariofronza.sigabot.app.resources"
}

tasks.withType<Test> {
    useJUnitPlatform()
}

tasks.matching { it.name == "checkComposeUiTestConfigurationForWasmJs" || it.name == "wasmJsBrowserTest" }.configureEach {
    enabled = false
}
