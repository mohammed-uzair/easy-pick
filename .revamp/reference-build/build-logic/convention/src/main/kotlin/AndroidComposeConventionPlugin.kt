import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType

class AndroidComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            apply(plugin = "org.jetbrains.kotlin.plugin.compose")
            val android = extensions.getByType<CommonExtension>()
            android.buildFeatures.compose = true
            // Only here: modules without the Compose checks would report the ids in this file as unknown.
            android.lint.lintConfig = rootProject.file("config/lint/lint.xml")
            dependencies {
                val bom = platform(libs.lib("androidx-compose-bom"))
                "implementation"(bom)
                "androidTestImplementation"(bom)
                "implementation"(libs.bundle("compose"))
                "debugImplementation"(libs.lib("androidx-compose-ui-tooling"))
                "debugImplementation"(libs.lib("androidx-compose-ui-test-manifest"))
                "lintChecks"(libs.lib("compose-lint-checks"))
            }
        }
}
