import java.util.Properties

plugins {
    id("prana.android.application")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(projects.core.model)
            implementation(projects.core.common)
            implementation(projects.core.designsystem)
            implementation(projects.core.domain)
            implementation(projects.core.data)
            implementation(projects.core.database)
            implementation(projects.core.analytics)
            implementation(projects.feature.counter)
            implementation(libs.jetbrains.navigation.compose)
            implementation(libs.koin.compose)
            implementation(libs.kotlinx.serialization.json)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.koin.android)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.androidx.profileinstaller)
        }
        androidUnitTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.koin.test)
            @OptIn(org.jetbrains.compose.ExperimentalComposeLibrary::class)
            implementation(compose.uiTest)
            implementation(libs.androidx.ui.test.manifest)
            implementation(libs.robolectric)
        }
    }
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

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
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

// Compose UI tests launch an empty ComponentActivity; the app module's unit tests
// only see it when it is in the debug manifest.
dependencies {
    debugImplementation(libs.androidx.ui.test.manifest)
}

// App unit tests run on the debug variant only: the UI tests need the debug-only
// test manifest above, and release runs would just repeat them.
androidComponents {
    beforeVariants(selector().withBuildType("release")) { it.enableUnitTest = false }
}
