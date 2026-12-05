plugins {
    id("prana.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // koin-core exposed as api so consumers can declare Koin modules.
            api(libs.koin.core)
            implementation(libs.kotlinx.coroutines.core)
        }
        androidUnitTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
