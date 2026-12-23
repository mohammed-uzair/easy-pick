import io.github.takahirom.roborazzi.RoborazziExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            apply(plugin = "easypick.android.library")
            apply(plugin = "easypick.android.compose")
            apply(plugin = "easypick.hilt")
            apply(plugin = "io.github.takahirom.roborazzi")
            extensions.configure<RoborazziExtension> {
                outputDir.set(file("src/test/screenshots"))
            }
            dependencies {
                "implementation"(project(":core:model"))
                "implementation"(project(":core:common"))
                "implementation"(project(":core:domain"))
                "implementation"(project(":core:mvi"))
                "implementation"(project(":core:navigation"))
                "implementation"(project(":core:designsystem"))
                "implementation"(project(":core:ui"))
                "implementation"(project(":core:analytics"))
                "implementation"(libs.bundle("lifecycle-compose"))
                "implementation"(libs.bundle("navigation3"))
                "implementation"(libs.lib("kotlinx-collections-immutable"))
                "testImplementation"(project(":core:testing"))
                "testImplementation"(libs.bundle("unit-test"))
                // Screenshot and UI tests run on the JVM.
                "testImplementation"(platform(libs.lib("androidx-compose-bom")))
                "testImplementation"(libs.bundle("robolectric-test"))
            }
        }
}
