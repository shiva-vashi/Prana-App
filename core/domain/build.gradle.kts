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
    }
}
