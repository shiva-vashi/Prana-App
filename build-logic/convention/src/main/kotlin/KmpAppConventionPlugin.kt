import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * `prana.kmp.app` — the shared app library (composeApp): `prana.kmp.feature`
 * plus the iOS framework the Xcode project links. The Android app shell lives
 * in :androidApp.
 */
class KmpAppConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("prana.kmp.feature")

        extensions.configure<KotlinMultiplatformExtension> {
            iosTargets().forEach { target ->
                target.binaries.framework {
                    baseName = "ComposeApp"
                    isStatic = true
                }
            }
        }
    }
}
