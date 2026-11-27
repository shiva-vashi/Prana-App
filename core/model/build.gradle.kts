plugins {
    id("prana.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // LocalDate appears in public model types, so expose it as api.
            api(libs.kotlinx.datetime)
        }
    }
}
