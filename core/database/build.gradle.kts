plugins {
    id("prana.kmp.library")
    alias(libs.plugins.sqldelight)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            api(libs.sqldelight.runtime)
        }
        androidMain.dependencies {
            implementation(libs.sqldelight.android.driver)
            implementation(libs.koin.android)
        }
        iosMain.dependencies {
            implementation(libs.sqldelight.native.driver)
        }
        androidUnitTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.sqldelight.sqlite.driver)
        }
    }
}

sqldelight {
    databases {
        create("PranaDatabase") {
            packageName.set("com.shivavashi.prana.database")
            // Schema snapshots for migration diffing (Section 8). Migration
            // correctness is asserted by PranaDatabaseSchemaTest, which runs in
            // the test JVM (the gradle verify task's worker JVM can't load the
            // sqlite-jdbc native lib on some Windows setups).
            schemaOutputDirectory.set(file("src/commonMain/sqldelight/databases"))
        }
    }
}
