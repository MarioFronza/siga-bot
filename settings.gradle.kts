plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "siga-bot"
include(":server:application")
include(":server:persistence")
include(":server:entity")
include(":server:extraction")
include(":server:usecases")
include(":server:http")
include(":server:integration")
include(":server:infrastructure")
include(":shared:api")
