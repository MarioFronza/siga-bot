plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    jvmToolchain(17)
}

val appVersion = version.toString()
val (major, minor, patch) = appVersion.split(".").map(String::toInt)
val signingKeystore = providers.environmentVariable("SIGNING_KEYSTORE")
val oneSignalAppId = providers.environmentVariable("ONESIGNAL_APP_ID")
    .orElse(providers.gradleProperty("oneSignalAppId"))
    .orElse("98fe2c2e-e4e5-4953-aafb-46faac044c66")

android {
    namespace = "br.com.mariofronza.sigabot.app"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "br.com.mariofronza.sigabot"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = major * 10000 + minor * 100 + patch
        versionName = appVersion
        buildConfigField("String", "ONESIGNAL_APP_ID", "\"${oneSignalAppId.get()}\"")
    }

    buildFeatures {
        buildConfig = true
    }

    if (signingKeystore.isPresent) {
        signingConfigs {
            create("release") {
                storeFile = file(signingKeystore.get())
                storePassword = providers.environmentVariable("SIGNING_STORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("SIGNING_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("SIGNING_KEY_PASSWORD").get()
            }
        }
        buildTypes.getByName("release").signingConfig = signingConfigs.getByName("release")
    }
}

dependencies {
    implementation(project(":app:shared"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.onesignal)
}
