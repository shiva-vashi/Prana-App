import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.CompileSdkSpec
import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/**
 * Settings shared by every Android module: compile/min SDK from the catalog,
 * Java 17, and an auto-derived namespace so module build files never have to
 * repeat them.
 */

/** e.g. ":core:model" -> "com.shivavashi.prana.core.model". */
internal val Project.defaultNamespace: String
    get() {
        val suffix = path.removePrefix(":").replace(':', '.').replace("-", "")
        return if (suffix.isEmpty()) "com.shivavashi.prana" else "com.shivavashi.prana.$suffix"
    }

/** Compose 1.13 needs API 37.1 (a minor SDK release) to compile against. */
private fun CompileSdkSpec.useCatalogSdk(project: Project) {
    val minor = project.libs.int("androidCompileSdkMinor")
    version = release(project.libs.int("androidCompileSdk")) { minorApiLevel = minor }
}

/** The Android target of a KMP library module (AGP 9 `com.android.kotlin.multiplatform.library`). */
internal fun Project.configureKmpAndroidLibrary(android: KotlinMultiplatformAndroidLibraryTarget) {
    val project = this
    android.apply {
        namespace = defaultNamespace
        compileSdk { useCatalogSdk(project) }
        minSdk = libs.int("androidMinSdk")
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
        // Robolectric and Compose UI tests run on the JVM and need merged resources.
        withHostTest {
            isIncludeAndroidResources = true
        }
    }
}

/** The Android application module (plain `com.android.application`, Kotlin built into AGP 9). */
internal fun Project.configureAndroidApplication(android: ApplicationExtension) {
    val project = this
    android.apply {
        compileSdk { useCatalogSdk(project) }
        if (namespace == null) namespace = defaultNamespace
        defaultConfig {
            minSdk = libs.int("androidMinSdk")
            targetSdk = libs.int("androidTargetSdk")
        }
        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
        }
    }
}
