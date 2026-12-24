import java.util.Properties

plugins {
    id("prana.android.application")
}

// Release signing reads from keystore.properties (gitignored) or the CI secret
// store. Falls back to the debug key so release builds work locally for smoke
// testing without the real upload key.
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
        // with a monotonic build number via -PversionCode=<n>.
        versionName = libs.versions.appVersionName.get()
        versionCode = (project.findProperty("versionCode") as String?)?.toInt()
            ?: libs.versions.appVersionCode.get().toInt()

        // Instrumented end-to-end tests (src/androidTest): each test runs in its
        // own process under the orchestrator, with app data wiped in between.
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        testInstrumentationRunnerArguments["clearPackageData"] = "true"
    }

    // The app's own languages, also in res/xml/locales_config.xml. Without this, the libraries' translations make
    // Google Play list 80 languages.
    androidResources.localeFilters += listOf("en", "hi", "te")

    // Every phone gets all languages, so that changing the language works offline.
    bundle.language.enableSplit = false

    testOptions {
        execution = "ANDROIDX_TEST_ORCHESTRATOR"
        // Robolectric unit tests read the app's texts and the bell.
        unitTests.isIncludeAndroidResources = true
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

// Google Play refuses a bundle signed with the debug key, so don't build one. The APK may still use that key.
val checkUploadKey = tasks.register("checkUploadKey") {
    val hasUploadKey = hasReleaseKeystore
    doLast {
        if (!hasUploadKey) {
            throw GradleException(
                "The release bundle needs the upload key: add keystore.properties " +
                    "(docs/release/google-play/publish-to-google-play.md), or run the App Release workflow.",
            )
        }
    }
}
tasks.matching { it.name == "buildReleasePreBundle" }.configureEach { dependsOn(checkUploadKey) }

// TranslationsTest reads the texts of every module.
tasks.withType<Test>().configureEach {
    inputs.files(
        rootProject.fileTree(".") { include("*/src/**/values*/strings.xml", "*/*/src/**/values*/strings.xml") },
    ).withPropertyName("texts").withPathSensitivity(PathSensitivity.RELATIVE)
}

dependencies {
    implementation(projects.composeApp)
    implementation(projects.core.designsystem)
    implementation(projects.core.domain)
    implementation(projects.feature.counter)
    implementation(projects.feature.crash)
    implementation(projects.feature.reminder)
    implementation(projects.feature.shortcuts)
    implementation(projects.feature.silence)
    implementation(projects.feature.widget)
    implementation(libs.androidx.activity.compose)
    implementation(libs.koin.android)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.profileinstaller)

    testImplementation(kotlin("test-junit"))
    testImplementation(projects.core.testing)
    testImplementation(libs.robolectric)

    androidTestImplementation(projects.feature.breath)
    androidTestImplementation(projects.feature.lotus)
    androidTestImplementation(projects.feature.settings)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.ui.test.manifest)
    androidTestUtil(libs.androidx.test.orchestrator)
}
