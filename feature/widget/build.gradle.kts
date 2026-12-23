plugins {
    id("prana.kmp.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.common)
            implementation(libs.kotlinx.coroutines.core)
        }
        androidHostTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.robolectric)
        }
    }
}
