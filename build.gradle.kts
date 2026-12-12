plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotest) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.compose.compiler) apply false
}

val releaseVersion = Regex(""""\."\s*:\s*"([^"]+)"""")
    .find(file(".release-please-manifest.json").readText())
    ?.groupValues?.get(1)
    ?: error("No version for \".\" in .release-please-manifest.json")

allprojects {
    group = "br.com.mariofronza"

    repositories {
        google()
        mavenCentral()
    }
}

project(":app").subprojects {
    version = releaseVersion
}

val catalog = libs

project(":server").subprojects {
    apply(plugin = "org.jetbrains.kotlin.jvm")

    extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension> {
        jvmToolchain(25)
        compilerOptions.freeCompilerArgs.add("-Xjsr305=strict")
    }

    tasks.withType<Test> {
        useJUnitPlatform()
        testLogging { events("passed", "skipped", "failed") }
        providers.gradleProperty("kotest.tags").orNull?.let { systemProperty("kotest.tags", it) }
    }

    dependencies {
        "testImplementation"(catalog.kotest.runner)
        "testImplementation"(catalog.mockk)
        "testRuntimeOnly"(catalog.junit.platform.launcher)
    }
}
