import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

// `internal` is essential: a public `Project.libs` extension would land on every
// consumer module's buildscript classpath and shadow Gradle's generated `libs`
// catalog accessor (which is what modules use for libs.androidx.*, etc.).
internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

/** iPhone and Apple-silicon simulator. Kotlin skips them on non-Mac hosts (Windows, CI). */
internal fun KotlinMultiplatformExtension.iosTargets(): List<KotlinNativeTarget> =
    listOf(iosArm64(), iosSimulatorArm64())

/** Reads an integer version (e.g. compileSdk) from the catalog. */
internal fun VersionCatalog.int(alias: String): Int =
    findVersion(alias).get().requiredVersion.toInt()
