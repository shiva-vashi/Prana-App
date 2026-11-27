plugins {
    id("prana.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // JapaSession and Outcome appear in repository signatures -> api.
            api(projects.core.model)
            api(projects.core.common)
            implementation(libs.kotlinx.coroutines.core)
        }
        androidUnitTest.dependencies {
            implementation(kotlin("test"))
            implementation(projects.core.testing)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
    }
}
