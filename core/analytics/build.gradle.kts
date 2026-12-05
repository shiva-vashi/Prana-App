plugins {
    id("prana.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // AppLogger/DefaultLogger are wrapped by the crash-reporting logger.
            api(projects.core.common)
        }
        androidUnitTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
