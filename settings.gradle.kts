import org.gradle.api.artifacts.result.UnresolvedDependencyResult

pluginManagement {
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
buildscript {
    // Gradle 9.9 doesn't keep this classpath in settings-gradle.lockfile: the version catalog replaces it.
    configurations.classpath { resolutionStrategy.activateDependencyLocking() }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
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
rootProject.name = "easy-pick"
include(
    ":app",
    ":baselineprofile",
    ":core:analytics",
    ":core:common",
    ":core:data",
    ":core:database",
    ":core:datastore",
    ":core:designsystem",
    ":core:domain",
    ":core:model",
    ":core:mvi",
    ":core:navigation",
    ":core:network",
    ":core:scanner",
    ":core:testing",
    ":core:ui",
    ":feature:home",
    ":feature:onboarding",
    ":feature:picking",
    ":feature:routes",
    ":feature:settings",
    ":feature:statistics",
    ":feature:tickets",
)

// Locks every configuration of every project. The root build's `lockDependencies` rewrites the lock files.
gradle.lifecycle.beforeProject {
    dependencyLocking.lockAllConfigurations()
    val projectConfigurations = configurations
    tasks.register("resolveAndLockAll") {
        notCompatibleWithConfigurationCache("Resolves configurations while it runs")
        doLast {
            val unresolved =
                projectConfigurations.filter { it.isCanBeResolved }.flatMap { configuration ->
                    configuration.incoming.resolutionResult.allDependencies
                        .filterIsInstance<UnresolvedDependencyResult>()
                        .map { "${configuration.name}: ${it.attempted.displayName}" }
                }
            if (unresolved.isNotEmpty()) throw GradleException("Unresolved:\n" + unresolved.joinToString("\n"))
        }
    }
}
