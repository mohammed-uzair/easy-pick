plugins {
    id("easypick.android.library")
    id("easypick.android.compose")
    id("easypick.hilt")
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.mohammeduzair.easypick.core.scanner"
}

roborazzi {
    outputDir.set(file("src/test/screenshots"))
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:navigation"))
    implementation(libs.bundles.camera)
    implementation(libs.bundles.lifecycle.compose)
    implementation(libs.bundles.navigation3)
    implementation(libs.androidx.activity.compose)

    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test)
    testImplementation(libs.bundles.robolectric.test)
}
