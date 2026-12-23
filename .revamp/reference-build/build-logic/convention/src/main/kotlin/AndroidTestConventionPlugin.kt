import com.android.build.api.dsl.TestExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure

/** Instrumented test modules that drive the app from outside, with the same flavors as the app. */
class AndroidTestConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            apply(plugin = "com.android.test")
            apply(plugin = "easypick.quality")
            extensions.configure<TestExtension> {
                configureAndroid(this)
                defaultConfig.targetSdk = libs.int("targetSdk")
                flavorDimensions += "backend"
                productFlavors.create("demo") { dimension = "backend" }
                productFlavors.create("live") { dimension = "backend" }
            }
        }
}
