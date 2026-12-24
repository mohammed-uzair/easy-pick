import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

/** Pure Kotlin modules: models, rules, contracts. */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            apply(plugin = "org.jetbrains.kotlin.jvm")
            apply(plugin = "easypick.quality")
            val bytecode = libs.findVersion("jvmTarget").get().requiredVersion
            extensions.configure<KotlinJvmProjectExtension> {
                jvmToolchain(libs.int("jvmToolchain"))
                compilerOptions.jvmTarget.set(JvmTarget.fromTarget(bytecode))
            }
            extensions.configure<JavaPluginExtension> {
                sourceCompatibility = JavaVersion.toVersion(bytecode)
                targetCompatibility = JavaVersion.toVersion(bytecode)
            }
            configureTestTasks()
            dependencies {
                "implementation"(libs.lib("kotlinx-coroutines-core"))
                "testImplementation"(libs.bundle("unit-test"))
                // Truth brings an older Guava; this only raises its version.
                constraints.add("testImplementation", libs.lib("guava"))
            }
        }
}
