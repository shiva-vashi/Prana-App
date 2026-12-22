plugins {
    id("prana.kmp.feature")
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.domain)
            implementation(projects.core.common)
            implementation(projects.core.designsystem)
            implementation(projects.core.model)
            implementation(libs.jetbrains.lifecycle.viewmodel)
            implementation(libs.jetbrains.lifecycle.viewmodel.compose)
            implementation(libs.jetbrains.navigation.compose)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
        }
        androidHostTest.dependencies {
            implementation(kotlin("test"))
            implementation(projects.core.testing)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)

            implementation(libs.compose.ui.test)
            implementation(libs.androidx.ui.test.manifest)
            implementation(libs.robolectric)
            implementation(libs.roborazzi)
            implementation(libs.roborazzi.compose)
            implementation(libs.roborazzi.rule)
        }
    }
}

// UI strings live in src/commonMain/composeResources/values/strings.xml.
compose.resources {
    packageOfResClass = "com.shivavashi.prana.feature.counter.generated.resources"
}

// Commit screenshot baselines so verifyRoborazzi can catch regressions in CI.
roborazzi {
    outputDir.set(layout.projectDirectory.dir("screenshots"))
}
