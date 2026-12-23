plugins {
    id("easypick.android.application")
    id("easypick.android.compose")
    id("easypick.hilt")
    alias(libs.plugins.androidx.baselineprofile)
    alias(libs.plugins.kotlin.serialization)
}
android {
    namespace = "com.mohammeduzair.easypick"
    defaultConfig {
        applicationId = "com.mohammeduzair.easypick"
        versionCode = 1
        versionName = "1.0.0"
    }
}
dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:navigation"))
    implementation(project(":core:network"))
    implementation(project(":core:database"))
    implementation(project(":core:data"))
    "demoImplementation"(project(":core:network-fake"))
    implementation(project(":feature:depots"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.compose.material3.navigation.suite)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.bundles.coil)
    implementation(libs.bundles.lifecycle.compose)
    implementation(libs.bundles.navigation3)
    implementation(libs.kotlinx.datetime)
    implementation(libs.timber)
    debugImplementation(libs.leakcanary.android)
    androidTestImplementation(libs.bundles.android.test)
    kspAndroidTest(libs.hilt.compiler)
    kspAndroidTest(libs.kotlin.metadata.jvm)
    testImplementation(libs.coil.test)
    implementation(libs.androidx.compose.ui.text.google.fonts)
    baselineProfile(project(":baselineprofile"))
}
