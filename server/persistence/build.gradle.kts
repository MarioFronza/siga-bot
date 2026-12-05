import org.flywaydb.core.Flyway
import org.jooq.codegen.gradle.CodegenTask
import org.testcontainers.postgresql.PostgreSQLContainer

buildscript {
    repositories {
        mavenCentral()
    }
    dependencies {
        classpath(libs.codegen.testcontainers.postgresql)
        classpath(libs.codegen.flyway.postgresql)
        classpath(libs.postgresql)
    }
}

plugins {
    alias(libs.plugins.jooq.codegen)
}

dependencies {
    implementation(project(":server:entity"))
    implementation(project(":server:usecases"))
    implementation(kotlin("reflect"))
    implementation(libs.spring.boot.starter.jooq)
    implementation(libs.spring.boot.starter.flyway)
    implementation(libs.flyway.postgresql)

    runtimeOnly(libs.postgresql)

    jooqCodegen(libs.postgresql)

    testImplementation(libs.spring.boot.starter.jooq.test)
    testImplementation(libs.spring.boot.testcontainers)
    testImplementation(libs.testcontainers.postgresql)
    testImplementation(libs.kotest.spring)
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
                packageName = "br.com.mariofronza.sigabot.persistence.jooq"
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
