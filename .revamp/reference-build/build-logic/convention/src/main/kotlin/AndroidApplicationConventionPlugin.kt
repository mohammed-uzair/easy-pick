import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            apply(plugin = "com.android.application")
            apply(plugin = "easypick.quality")
            extensions.configure<ApplicationExtension> {
                configureAndroid(this)
                defaultConfig.targetSdk = libs.int("targetSdk")
                androidResources.generateLocaleConfig = true
                flavorDimensions += "backend"
                productFlavors.create("demo") {
                    dimension = "backend"
                    isDefault = true
                    applicationIdSuffix = ".demo"
                }
                productFlavors.create("live") { dimension = "backend" }
                buildTypes.named("debug") { applicationIdSuffix = ".debug" }
                // Without the variables a release build uses the debug key, so anyone can build it.
                val storePath = providers.environmentVariable("SIGNING_STORE_FILE").orNull
                val releaseKey =
                    if (storePath.isNullOrBlank()) {
                        signingConfigs.getByName("debug")
                    } else {
                        signingConfigs.create("release") {
                            storeFile = rootProject.file(storePath)
                            storePassword = providers.environmentVariable("SIGNING_STORE_PASSWORD").orNull
                            keyAlias = providers.environmentVariable("SIGNING_KEY_ALIAS").orNull
                            keyPassword = providers.environmentVariable("SIGNING_KEY_PASSWORD").orNull
                        }
                    }
                buildTypes.named("release") {
                    signingConfig = releaseKey
                    isMinifyEnabled = true
                    isShrinkResources = true
                    proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
                }
            }
        }
}
