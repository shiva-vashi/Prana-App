plugins {
    id("prana.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.domain)
            api(projects.core.common)
            api(projects.core.model)
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}
