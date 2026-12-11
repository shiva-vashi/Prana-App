import io.gitlab.arturbosch.detekt.extensions.DetektExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask
import org.jlleitschuh.gradle.ktlint.KtlintExtension

/**
 * `prana.quality` — wires Detekt, ktlint, and Kover into a module uniformly.
 * Applied automatically by the base conventions, so every module is covered
 * without repeating config (Section 11 of the plan).
 */
class QualityConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        with(pluginManager) {
            apply("io.gitlab.arturbosch.detekt")
            apply("org.jlleitschuh.gradle.ktlint")
            apply("org.jetbrains.kotlinx.kover")
        }

        // Any compiler warning (deprecations included) fails the build.
        tasks.withType<KotlinCompilationTask<*>>().configureEach {
            compilerOptions.allWarningsAsErrors.set(true)
        }

        extensions.configure<DetektExtension> {
            buildUponDefaultConfig = true
            parallel = true
            config.setFrom(rootProject.files("config/detekt/detekt.yml"))
            // KMP source sets (detekt silently skips directories that don't exist).
            source.setFrom(
                "src/commonMain/kotlin",
                "src/androidMain/kotlin",
                "src/iosMain/kotlin",
                "src/commonTest/kotlin",
                "src/androidHostTest/kotlin",
                "src/main/kotlin",
                "src/test/kotlin",
            )
        }

        extensions.configure<KtlintExtension> {
            android.set(true)
            ignoreFailures.set(false)
            filter {
                // Normalise separators so this works on Windows too, and never
                // lint generated or build output (e.g. Compose resource classes).
                exclude { entry ->
                    val path = entry.file.path.replace('\\', '/')
                    "/build/" in path || "/generated/" in path
                }
            }
        }
    }
}
