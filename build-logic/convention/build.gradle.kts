import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    `kotlin-dsl`
}

group = "com.shivavashi.prana.buildlogic"

// Match the JVM target the Android Gradle Plugin requires (17).
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
        allWarningsAsErrors = true
    }
}

dependencies {
    compileOnly(buildLibs.android.gradlePlugin)
    compileOnly(buildLibs.kotlin.gradlePlugin)
    compileOnly(buildLibs.compose.gradlePlugin)
    compileOnly(buildLibs.composeCompiler.gradlePlugin)
    compileOnly(buildLibs.detekt.gradlePlugin)
    compileOnly(buildLibs.ktlint.gradlePlugin)
    compileOnly(buildLibs.kover.gradlePlugin)
}

// Register each convention plugin under a stable id so modules apply it with
// a single `plugins { id("prana.<name>") }` line.
gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "prana.kmp.library"
            implementationClass = "KmpLibraryConventionPlugin"
        }
        register("kmpFeature") {
            id = "prana.kmp.feature"
            implementationClass = "KmpFeatureConventionPlugin"
        }
        register("kmpApp") {
            id = "prana.kmp.app"
            implementationClass = "KmpAppConventionPlugin"
        }
        register("androidApplication") {
            id = "prana.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("quality") {
            id = "prana.quality"
            implementationClass = "QualityConventionPlugin"
        }
    }
}
