plugins {
    id("prana.kmp.app")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.model)
            implementation(projects.core.common)
            implementation(projects.core.designsystem)
            implementation(projects.core.domain)
            implementation(projects.core.data)
            implementation(projects.core.database)
            implementation(projects.core.analytics)
            implementation(projects.feature.counter)
            implementation(projects.feature.reminder)
            implementation(projects.feature.settings)
            implementation(projects.feature.backup)
            implementation(projects.feature.breath)
            implementation(projects.feature.sankalpa)
            implementation(projects.feature.lotus)
            implementation(projects.feature.silence)
            implementation(projects.feature.crash)
            implementation(projects.feature.widget)
            implementation(projects.feature.shortcuts)
            implementation(libs.jetbrains.navigation.compose)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.jetbrains.lifecycle.viewmodel)
            implementation(libs.jetbrains.lifecycle.viewmodel.compose)
            implementation(libs.kotlinx.serialization.json)
        }
        androidHostTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.koin.test)
            implementation(libs.compose.ui.test)
            implementation(libs.androidx.ui.test.manifest)
            implementation(libs.robolectric)
        }
    }
}

// UI strings live in src/commonMain/composeResources/values/strings.xml.
compose.resources {
    packageOfResClass = "com.shivavashi.prana.generated.resources"
}
