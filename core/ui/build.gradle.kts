plugins {
    id("easypick.android.library")
    id("easypick.android.compose")
    id("easypick.hilt")
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.mohammeduzair.easypick.core.ui"
}

roborazzi {
    outputDir.set(file("src/test/screenshots"))
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:domain"))
    implementation(project(":core:designsystem"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.collections.immutable)

    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test)
    testImplementation(libs.bundles.robolectric.test)
}
