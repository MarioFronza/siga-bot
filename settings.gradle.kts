pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "siga-bot"
include(":server:domain")
include(":server:application")
include(":server:infrastructure")
include(":shared:api")
include(":app:shared")
include(":app:androidApp")
include(":app:desktopApp")
include(":app:webApp")
