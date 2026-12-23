import com.diffplug.gradle.spotless.SpotlessExtension
import dev.detekt.gradle.extensions.DetektExtension
import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType

/** Formatting, static analysis, coverage, module rules, and the two tasks everybody runs. */
class QualityConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            apply(plugin = "com.diffplug.spotless")
            apply(plugin = "dev.detekt")
            apply(plugin = "org.jetbrains.kotlinx.kover")
            extensions.configure<SpotlessExtension> {
                kotlin {
                    target("src/**/*.kt")
                    ktlint(libs.findVersion("ktlint").get().requiredVersion)
                }
                kotlinGradle {
                    target("*.gradle.kts")
                    ktlint(libs.findVersion("ktlint").get().requiredVersion)
                }
            }
            extensions.configure<DetektExtension> {
                buildUponDefaultConfig.set(true)
                config.setFrom(rootProject.files("config/detekt/detekt.yml"))
                // The default list misses the flavor source sets, such as src/demo.
                source.setFrom("src")
            }
            dependencies {
                "detektPlugins"(libs.lib("compose-rules-detekt"))
            }
            configureCoverage()
            registerModuleRules()
            registerQualityTasks()
        }

    /** Coverage from the debug unit tests only, so checking it doesn't compile every release variant. */
    private fun Project.configureCoverage() {
        val kover = extensions.getByType<KoverProjectExtension>()

        fun measure(variantName: String?) =
            kover.currentProject.createVariant("coverage") { variantName?.let { add(it) } }

        pluginManager.withPlugin("org.jetbrains.kotlin.jvm") { measure("jvm") }
        pluginManager.withPlugin("com.android.library") { measure("debug") }
        pluginManager.withPlugin("com.android.application") { measure("demoDebug") }
        pluginManager.withPlugin("com.android.test") { measure(null) }
    }

    private fun Project.registerQualityTasks() {
        val quick =
            tasks.register("qualityQuick") {
                group = "verification"
                description = "Static analysis, module rules and unit tests of this module."
                dependsOn("detekt", "checkModuleDependencies")
            }
        val full =
            tasks.register("qualityFull") {
                group = "verification"
                description = "Everything CI runs for this module."
                dependsOn(quick, "spotlessCheck")
            }
        pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
            quick.configure { dependsOn("test", "detektMain", "detektTest") }
        }
        pluginManager.withPlugin("com.android.library") {
            quick.configure { dependsOn("testDebugUnitTest", "detektDebug", "detektDebugUnitTest") }
            full.configure { dependsOn("lintDebug") }
        }
        pluginManager.withPlugin("com.android.application") {
            quick.configure { dependsOn("testDemoDebugUnitTest", "detektDemoDebug", "detektDemoDebugUnitTest") }
            full.configure { dependsOn("lintDemoDebug", "assembleDemoDebug", "assembleDemoRelease") }
        }
        pluginManager.withPlugin("com.android.test") {
            // com.android.test projects have no lint tasks.
            full.configure { dependsOn("assembleDemoNonMinifiedRelease") }
        }
        pluginManager.withPlugin("io.github.takahirom.roborazzi") {
            full.configure { dependsOn("verifyRoborazziDebug") }
        }
    }
}
