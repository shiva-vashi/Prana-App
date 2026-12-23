rootProject.name = "PranaApp"

pluginManagement {
    // Convention plugins (prana.*) come from the build-logic included build.
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

// Lets modules reference each other as `projects.core.model` instead of strings.
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

dependencyResolutionManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
    }
}

// Modules are wired as each phase delivers them.
include(":androidApp")
include(":composeApp")
include(":core:model")
include(":core:common")
include(":core:designsystem")
include(":core:domain")
include(":core:database")
include(":core:data")
include(":core:analytics")
include(":core:testing")
include(":feature:counter")
include(":feature:reminder")
include(":feature:settings")
include(":feature:backup")
include(":feature:breath")
include(":feature:sankalpa")
include(":feature:lotus")
include(":feature:silence")
include(":feature:crash")
include(":feature:widget")
include(":feature:shortcuts")
