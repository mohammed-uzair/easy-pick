import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            apply(plugin = "com.android.library")
            apply(plugin = "easypick.quality")
            extensions.configure<LibraryExtension> {
                configureAndroid(this)
                // targetSdk no longer exists on library defaultConfig; set it for lint and tests.
                lint.targetSdk = libs.int("targetSdk")
                testOptions.targetSdk = libs.int("targetSdk")
            }
        }
}
