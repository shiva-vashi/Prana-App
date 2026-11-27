import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project

/**
 * Settings shared by every Android module (library or application): compile/min
 * SDK from the catalog, Java 17, and an auto-derived namespace so module build
 * files never have to repeat them.
 */
internal fun Project.configureAndroidCommon(
    commonExtension: CommonExtension<*, *, *, *, *, *>,
) {
    commonExtension.apply {
        compileSdk = libs.int("androidCompileSdk")

        defaultConfig {
            minSdk = libs.int("androidMinSdk")
        }

        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
        }

        // e.g. ":core:model" -> "com.shivavashi.prana.core.model"
        if (namespace == null) {
            val suffix = path.removePrefix(":").replace(':', '.').replace("-", "")
            namespace = if (suffix.isEmpty()) "com.shivavashi.prana" else "com.shivavashi.prana.$suffix"
        }
    }
}
