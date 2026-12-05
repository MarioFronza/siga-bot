plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.spring) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotest) apply false
    alias(libs.plugins.ksp) apply false
}

allprojects {
    group = "br.com.mariofronza"
}

val catalog = libs

project(":server").subprojects {
    apply(plugin = "org.jetbrains.kotlin.jvm")
    apply(plugin = "org.jetbrains.kotlin.plugin.spring")

    repositories {
        mavenCentral()
    }

    extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension> {
        jvmToolchain(25)
        compilerOptions.freeCompilerArgs.add("-Xjsr305=strict")
    }

    tasks.withType<Test> {
        useJUnitPlatform()
        testLogging { events("passed", "skipped", "failed") }
    }

    dependencies {
        "implementation"(platform(catalog.spring.boot.bom))

        "testImplementation"(platform(catalog.spring.boot.bom))
        "testImplementation"(catalog.kotest.runner)
        "testImplementation"(catalog.mockk)
        "testImplementation"(catalog.spring.test)
        "testRuntimeOnly"(catalog.junit.platform.launcher)
    }
}
