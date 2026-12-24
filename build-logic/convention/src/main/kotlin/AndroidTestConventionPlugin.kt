import com.android.build.api.dsl.TestExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure

/** Instrumented test modules that drive the app from outside. */
class AndroidTestConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            apply(plugin = "com.android.test")
            apply(plugin = "easypick.quality")
            extensions.configure<TestExtension> {
                configureAndroid(this)
                defaultConfig.targetSdk = libs.int("targetSdk")
            }
            // The benchmark library asks for a Wire release with a known vulnerability.
            dependencies.constraints.add("implementation", libs.lib("wire-runtime"))
        }
    }
}
