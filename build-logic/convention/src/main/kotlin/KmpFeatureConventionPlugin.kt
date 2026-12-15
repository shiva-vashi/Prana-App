import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.plugins.ExtensionAware
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * `prana.kmp.feature` — a feature module: `prana.kmp.library` plus Compose and
 * the Compose UI dependencies every feature needs. (DI/testing deps are added
 * in later phases.) The Japa Counter in Phase 5 is the first consumer.
 */
class KmpFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        with(pluginManager) {
            apply("prana.kmp.library")
            apply("org.jetbrains.compose")
            apply("org.jetbrains.kotlin.plugin.compose")
        }

        extensions.configure<KotlinMultiplatformExtension> {
            // Compose Multiplatform resources (strings.xml under composeResources/)
            // are packaged as Android resources, which the KMP library target
            // leaves off by default.
            (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget> {
                androidResources.enable = true
            }
            sourceSets.getByName("commonMain").dependencies {
                listOf(
                    "compose-runtime",
                    "compose-foundation",
                    "compose-material3",
                    "compose-ui",
                    "compose-components-resources",
                ).forEach { alias -> implementation(libs.findLibrary(alias).get()) }
            }
        }
    }
}
