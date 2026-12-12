import org.flywaydb.core.Flyway
import org.jooq.codegen.gradle.CodegenTask
import org.testcontainers.postgresql.PostgreSQLContainer

buildscript {
    repositories {
        mavenCentral()
    }
    dependencies {
        classpath(libs.testcontainers.postgresql)
        classpath(libs.flyway.postgresql)
        classpath(libs.postgresql)
    }
}

plugins {
    application
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.jooq.codegen)
}

application {
    applicationName = "siga-bot"
    mainClass.set("br.com.mariofronza.sigabot.infrastructure.MainKt")
    applicationDefaultJvmArgs = listOf(
        "-Duser.timezone=UTC",
        "-XX:MaxRAMPercentage=75",
        "-Dio.ktor.server.engine.ShutdownHook=false",
        "--enable-native-access=ALL-UNNAMED",
    )
}

dependencies {
    implementation(project(":server:domain"))
    implementation(project(":server:application"))
    implementation(project(":shared:api"))
    implementation(kotlin("reflect"))
    implementation(libs.arrow.fx.coroutines)
    implementation(libs.suspendapp)
    implementation(libs.suspendapp.ktor)

    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.server.resources)
    implementation(libs.ktor.server.status.pages)
    implementation(libs.ktor.server.auth)
    implementation(libs.ktor.server.auth.jwt)
    implementation(libs.ktor.server.rate.limit)
    implementation(libs.ktor.server.metrics.micrometer)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.java.jwt)

    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.java)
    implementation(libs.ktor.client.encoding)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.jsoup)
    compileOnly(libs.jspecify)

    implementation(libs.jooq)
    implementation(libs.hikari)
    implementation(platform(libs.jackson.bom))
    implementation(libs.flyway.core)
    implementation(libs.flyway.postgresql)
    implementation(libs.postgresql)
    jooqCodegen(libs.postgresql)

    implementation(libs.bcrypt)
    implementation(libs.micrometer.prometheus)
    runtimeOnly(libs.logback.classic)

    testImplementation(libs.testcontainers.postgresql)
    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.konsist)
    testImplementation(libs.kotlinx.coroutines.test)
}

val migrations = layout.projectDirectory.dir("src/main/resources/db/migration")
var codegenDatabase: PostgreSQLContainer? = null

jooq {
    configuration {
        generator {
            name = "org.jooq.codegen.KotlinGenerator"
            database {
                name = "org.jooq.meta.postgres.PostgresDatabase"
                inputSchema = "public"
                excludes = "flyway_schema_history"
            }
            generate {
                isKotlinNotNullRecordAttributes = true
            }
            target {
                packageName = "br.com.mariofronza.sigabot.infrastructure.persistence.jooq"
            }
        }
    }
}

val codegenJdbcProperties = listOf("url", "user", "password").map { "jooq.codegen.jdbc.$it" }

val stopCodegenDatabase = tasks.register("stopCodegenDatabase") {
    doLast {
        codegenJdbcProperties.forEach(System::clearProperty)
        codegenDatabase?.stop()
    }
}

tasks.named<CodegenTask>("jooqCodegen") {
    inputs.dir(migrations)
    doFirst {
        val database = PostgreSQLContainer("postgres:18-alpine").apply { start() }
        codegenDatabase = database
        Flyway.configure(Flyway::class.java.classLoader)
            .dataSource(database.jdbcUrl, database.username, database.password)
            .locations("filesystem:${migrations.asFile}")
            .load()
            .migrate()
        codegenJdbcProperties.zip(listOf(database.jdbcUrl, database.username, database.password))
            .forEach { (key, value) -> System.setProperty(key, value) }
    }
    finalizedBy(stopCodegenDatabase)
}

configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension> {
    sourceSets.named("main") { kotlin.srcDir(tasks.named("jooqCodegen")) }
}

evaluationDependsOn(":app:webApp")

tasks.processResources {
    from(project(":app:webApp").tasks.named("wasmJsBrowserDistribution")) { into("web") }
}
