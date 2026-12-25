buildscript {
    // The plugin classpath is not a project configuration, so it is locked on its own.
    configurations.classpath {
        resolutionStrategy.activateDependencyLocking()
        // The Roborazzi plugin publishes this exclude, but Gradle drops it once lock constraints apply.
        exclude(group = "junit", module = "junit")
    }
    // The plugins ask for releases with known vulnerabilities. A constraint only raises what they bring.
    dependencies {
        constraints {
            add("classpath", libs.bouncycastle.pkix)
            add("classpath", libs.bouncycastle.provider)
            add("classpath", libs.commons.lang3)
            add("classpath", libs.freemarker)
            add("classpath", libs.jdom2)
            add("classpath", libs.jose4j)
        }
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
    alias(libs.plugins.sonarqube)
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
            "com.mohammeduzair.easypick.core.network.*",
            "com.mohammeduzair.easypick.core.database.*",
            "com.mohammeduzair.easypick.core.datastore.*",
            "com.mohammeduzair.easypick.feature.*ViewModel*",
        )
        // Classes written by Hilt, Room and kotlinx.serialization, and the wiring that only feeds them.
        excludes.classes(
            "*_Factory*",
            "*_HiltModules*",
            "*_MembersInjector*",
            "*.Hilt_*",
            "*_Impl*",
            "hilt_aggregated_deps.*",
            "*.di.*",
            "*\$\$serializer",
        )
    }
    verify.rule("Line coverage of rules, data, network, storage and view models") { minBound(80) }
}

// SonarQube Cloud counts every file the coverage report leaves out as not covered, so it gets the same
// scope as the filters above.
val sourcesWithoutCoverage =
    fileTree(rootDir) {
        include("*/src/main/**/*.kt", "*/*/src/main/**/*.kt")
        exclude(
            fileTree(rootDir) {
                include(
                    "core/domain/src/main/**/*.kt",
                    "core/data/src/main/**/*.kt",
                    "core/network/src/main/**/*.kt",
                    "core/database/src/main/**/*.kt",
                    "core/datastore/src/main/**/*.kt",
                )
                include("feature/*/src/main/**/*ViewModel*.kt")
                exclude("**/di/**")
            }.map { it.relativeTo(rootDir).invariantSeparatorsPath },
        )
    }

// CI runs this on the main branch. The token comes from the SONAR_TOKEN environment variable.
sonar {
    properties {
        property("sonar.host.url", "https://sonarcloud.io")
        property("sonar.organization", "mohammed-uzair")
        property("sonar.projectKey", "mohammed-uzair_easy-pick")
        property(
            "sonar.coverage.jacoco.xmlReportPaths",
            layout.buildDirectory
                .file("reports/kover/reportCoverage.xml")
                .get()
                .asFile.absolutePath,
        )
        // Relative to the source folder, so a pattern matches from the project or from a module.
        property(
            "sonar.coverage.exclusions",
            sourcesWithoutCoverage.map { "**/src/main/" + it.invariantSeparatorsPath.substringAfter("/src/main/") },
        )
    }
}

tasks.named("sonar") { dependsOn("koverXmlReportCoverage") }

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
