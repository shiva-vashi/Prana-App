// Standalone included build that produces the convention plugins used by every
// module. It reuses the root version catalog so versions stay in one place.
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        // Named 'buildLibs' (not 'libs') so build-logic's generated accessor
        // doesn't leak onto consumer modules' classpath and shadow their own
        // 'libs' accessor. Same underlying catalog file.
        create("buildLibs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "build-logic"
include(":convention")
