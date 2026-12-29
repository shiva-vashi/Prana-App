plugins {
    id("prana.kmp.library")
    alias(libs.plugins.kotlin.serialization)
}

// SmokeBackupsTest reads them.
tasks.withType<Test>().configureEach {
    inputs.dir(rootProject.file("deployments/emulator/smoke/backups"))
        .withPropertyName("smokeBackups").withPathSensitivity(PathSensitivity.RELATIVE)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.domain)
            implementation(projects.core.database)
            implementation(projects.core.common)
            implementation(libs.sqldelight.coroutines)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
        }
        androidHostTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.sqldelight.sqlite.driver)
        }
    }
}
