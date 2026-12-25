import com.android.build.api.variant.BuildConfigField
import java.util.Properties

plugins {
    id("easypick.android.application")
    id("easypick.android.compose")
    id("easypick.hilt")
    alias(libs.plugins.androidx.baselineprofile)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}
// Firebase needs a configuration file that is not part of the repository.
if (file("google-services.json").exists()) {
    apply(
        plugin =
            libs.plugins.google.services
                .get()
                .pluginId,
    )
    apply(
        plugin =
            libs.plugins.firebase.crashlytics
                .get()
                .pluginId,
    )
}

// The one place to raise the version. The version code follows from it, so minor and patch stay below 100.
val versionFile = rootProject.layout.projectDirectory.file("version.properties")
val versionText = providers.fileContents(versionFile).asText.get()
val appVersion: String = Properties().apply { load(versionText.reader()) }.getProperty("version")
val versionParts = appVersion.split(".").map(String::toInt)
require(versionParts.size == 3 && versionParts.drop(1).all { it < 100 }) { "Not a version: $appVersion" }

// The server's address is built into the app, so moving to another host needs an app update.
val stagingUrl = "https://http--api-staging--7sq2hp7nfwmn.code.run/v1/"
val productionUrl = "https://http--api--7sq2hp7nfwmn.code.run/v1/"

android {
    namespace = "com.mohammeduzair.easypick"
    buildFeatures.buildConfig = true
    defaultConfig {
        applicationId = "com.mohammeduzair.easypick"
        versionCode = versionParts[0] * 10_000 + versionParts[1] * 100 + versionParts[2]
        versionName = appVersion
        testInstrumentationRunner = "com.mohammeduzair.easypick.HiltTestRunner"
        testInstrumentationRunnerArguments["clearPackageData"] = "true"
    }
    testOptions {
        animationsDisabled = true
        execution = "ANDROIDX_TEST_ORCHESTRATOR"
        managedDevices.localDevices.create("ciApi37") {
            device = "Pixel 6"
            apiLevel = 37
            systemImageSource = "aosp-atd"
        }
    }
    // Libraries bring many more languages; the app has these two.
    androidResources.localeFilters += listOf("en", "ar")
}
// Set per variant, so the build types the baseline profile plugin adds get an address too.
androidComponents {
    onVariants { variant ->
        val url = if (variant.buildType == "release") productionUrl else stagingUrl
        variant.buildConfigFields?.put("API_URL", BuildConfigField("String", "\"$url\"", null))
    }
}
// Device tests run in a workflow of their own; compiling them here catches one that no longer builds.
tasks.named("qualityFull") { dependsOn("assembleDebugAndroidTest") }
roborazzi {
    outputDir.set(file("src/test/screenshots"))
}

dependencies {
    implementation(project(":core:analytics"))
    implementation(project(":core:common"))
    implementation(project(":core:data"))
    implementation(project(":core:database"))
    implementation(project(":core:datastore"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:domain"))
    implementation(project(":core:model"))
    implementation(project(":core:mvi"))
    implementation(project(":core:navigation"))
    implementation(project(":core:network"))
    implementation(project(":core:scanner"))
    implementation(project(":core:ui"))
    implementation(project(":feature:home"))
    implementation(project(":feature:onboarding"))
    implementation(project(":feature:picking"))
    implementation(project(":feature:routes"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:statistics"))
    implementation(project(":feature:tickets"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.compose.material3.navigation.suite)
    implementation(libs.androidx.metrics.performance)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.bundles.lifecycle.compose)
    implementation(libs.bundles.navigation3)
    implementation(libs.timber)
    debugImplementation(libs.leakcanary.android)
    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test)
    testImplementation(libs.bundles.robolectric.test)
    androidTestImplementation(libs.bundles.android.test)
    androidTestImplementation(libs.leakcanary.android.instrumentation)
    androidTestImplementation(project(":core:mockapi"))
    androidTestImplementation(project(":core:testclock"))
    androidTestImplementation(libs.androidx.work.testing)
    androidTestUtil(libs.androidx.test.orchestrator)
    kspAndroidTest(libs.hilt.compiler)
    kspAndroidTest(libs.kotlin.metadata.jvm)
    baselineProfile(project(":baselineprofile"))
}
