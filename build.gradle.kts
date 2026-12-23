buildscript {
    // The plugin classpath is not a project configuration, so it is locked on its own.
    configurations.classpath {
        resolutionStrategy.activateDependencyLocking()
        // The Roborazzi plugin publishes this exclude, but Gradle drops it once lock constraints apply.
        exclude(group = "junit", module = "junit")
    }
}
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.androidx.baselineprofile) apply false
    alias(libs.plugins.androidx.room3) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.firebase.crashlytics) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.spotless)
    alias(libs.plugins.kover)
}

dependencies {
    subprojects.filter { it.buildFile.exists() && it.path != ":baselineprofile" }.forEach { kover(it) }
}

// Modules format their own files. The root covers what belongs to no module.
spotless {
    val ktlintVersion =
        libs.versions.ktlint
            .get()
    kotlin {
        target("build-logic/convention/src/**/*.kt")
        ktlint(ktlintVersion)
    }
    kotlinGradle {
        target("*.gradle.kts", "build-logic/*.gradle.kts", "build-logic/convention/*.gradle.kts")
        ktlint(ktlintVersion)
    }
}

// Root has no code of its own; this collects the "coverage" variant of every module.
kover.currentProject.createVariant("coverage") {}

kover.reports {
    filters {
        // The code that holds the logic. Screens are covered by screenshot and UI tests.
        includes.classes(
            "com.mohammeduzair.easypick.core.domain.*",
            "com.mohammeduzair.easypick.core.data.*",
            "com.mohammeduzair.easypick.feature.*ViewModel*",
        )
        // Classes written by Hilt and Room, and the wiring that only feeds them.
        excludes.classes(
            "*_Factory*",
            "*_HiltModules*",
            "*_MembersInjector*",
            "*.Hilt_*",
            "*_Impl*",
            "hilt_aggregated_deps.*",
            "*.di.*",
        )
    }
    verify.rule("Line coverage of rules, data and view models") { minBound(80) }
}

tasks.register("qualityFull") {
    group = "verification"
    description = "Everything CI runs. The modules add their own part."
    dependsOn("koverVerifyCoverage", "spotlessCheck")
}

tasks.register("lockDependencies") {
    group = "dependencies"
    description = "Resolves everything, build logic included. Add --write-locks to rewrite the lock files."
    dependsOn(allprojects.map { "${it.path.removeSuffix(":")}:resolveAndLockAll" })
    val buildLogic = gradle.includedBuild("build-logic")
    dependsOn(listOf(":resolveAndLockAll", ":convention:resolveAndLockAll").map(buildLogic::task))
}
