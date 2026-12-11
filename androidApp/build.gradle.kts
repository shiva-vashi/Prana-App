import java.util.Properties

plugins {
    id("prana.android.application")
}

// Release signing reads from keystore.properties (gitignored) or the CI secret
// store. Falls back to the debug key so release builds work locally for smoke
// testing without the real upload key (Section 13).
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}
val hasReleaseKeystore = keystorePropertiesFile.exists()

android {
    // compileSdk, minSdk, targetSdk and Java 17 come from the convention plugin.
    namespace = "com.shivavashi.prana"

    defaultConfig {
        applicationId = "com.shivavashi.prana"
        // Version is single-sourced in the catalog; CI can override versionCode
        // with a monotonic build number via -PversionCode=<n> (Section 16).
        versionName = libs.versions.appVersionName.get()
        versionCode = (project.findProperty("versionCode") as String?)?.toInt()
            ?: libs.versions.appVersionCode.get().toInt()
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".dev"
            isDebuggable = true
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = if (hasReleaseKeystore) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }
}

dependencies {
    implementation(projects.composeApp)
    implementation(projects.feature.counter)
    implementation(libs.androidx.activity.compose)
    implementation(libs.koin.android)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.profileinstaller)
}
