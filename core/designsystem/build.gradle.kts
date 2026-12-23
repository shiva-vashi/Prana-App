plugins {
    id("prana.kmp.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.jetbrains.navigation.compose)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
        }
        androidHostTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.compose.ui.test)
            implementation(libs.androidx.ui.test.manifest)
            implementation(libs.robolectric)
        }
    }
}

// The strings of the shared pieces live in src/commonMain/composeResources/values/strings.xml.
compose.resources {
    packageOfResClass = "com.shivavashi.prana.designsystem.generated.resources"
}
