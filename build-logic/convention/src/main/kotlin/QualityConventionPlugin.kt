import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask
import org.jlleitschuh.gradle.ktlint.KtlintExtension

/**
 * `prana.quality` — wires Detekt, ktlint, and Kover into a module uniformly.
 * Applied automatically by the base conventions, so every module is covered
 * without repeating config.
 */
class QualityConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        with(pluginManager) {
            apply("dev.detekt")
            apply("org.jlleitschuh.gradle.ktlint")
            apply("org.jetbrains.kotlinx.kover")
        }

        // Any compiler warning (deprecations included) fails the build.
        tasks.withType<KotlinCompilationTask<*>>().configureEach {
            compilerOptions.allWarningsAsErrors.set(true)
        }

        extensions.configure<DetektExtension> {
            buildUponDefaultConfig.set(true)
            parallel.set(true)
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
                "src/androidTest/kotlin",
            )
        }

        tasks.withType<Detekt>().configureEach {
            // Never analyse generated code (SQLDelight, Compose resources).
            exclude { "/build/" in it.file.path.replace('\\', '/') }
        }
        // Detekt 2 runs many rules (unused private members, long parameter
        // lists, ...) only in its type-aware tasks, so `detekt` runs those too:
        // the first two names are the KMP modules', the last two :androidApp's.
        val typeAwareTasks = setOf(
            "detektMainAndroid",
            "detektHostTestAndroid",
            "detektDebug",
            "detektDebugUnitTest",
        )
        tasks.named("detekt") {
            dependsOn(tasks.withType<Detekt>().matching { it.name in typeAwareTasks })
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
