import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * `prana.android.application` — the Android app shell (androidApp). Under AGP 9
 * an application can't share a module with Kotlin Multiplatform, so this is a
 * plain Android app (Kotlin is built into AGP 9) that depends on the shared
 * :composeApp library. applicationId, version and build types stay in the
 * module build file.
 */
class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        with(pluginManager) {
            apply("com.android.application")
            apply("org.jetbrains.kotlin.plugin.compose")
            apply("prana.quality")
        }

        extensions.configure<ApplicationExtension> {
            configureAndroidApplication(this)
        }
    }
}
