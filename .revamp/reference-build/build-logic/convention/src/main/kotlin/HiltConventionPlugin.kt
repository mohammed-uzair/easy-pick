import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.dependencies

class HiltConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            apply(plugin = "com.google.devtools.ksp")
            dependencies {
                "ksp"(libs.lib("hilt-compiler"))
                // Hilt 2.61 cannot read Kotlin 2.5 metadata without this. Remove once Dagger ships a newer kotlin-metadata-jvm.
                "ksp"(libs.lib("kotlin-metadata-jvm"))
            }
            // Pure Kotlin modules get the Dagger part only; Android modules also get the Hilt plugin.
            pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
                dependencies { "implementation"(libs.lib("hilt-core")) }
            }
            pluginManager.withPlugin("com.android.base") {
                apply(plugin = "com.google.dagger.hilt.android")
                dependencies { "implementation"(libs.lib("hilt-android")) }
            }
        }
}
