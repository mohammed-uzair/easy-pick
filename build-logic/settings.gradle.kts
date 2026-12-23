import org.gradle.api.artifacts.result.UnresolvedDependencyResult

pluginManagement {
    repositories {
        google()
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
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        create("libs") { from(files("../gradle/libs.versions.toml")) }
    }
}
rootProject.name = "build-logic"
include(":convention")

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
