plugins {
    id("easypick.android.library")
    id("easypick.android.compose")
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.mohammeduzair.easypick.core.designsystem"
}

roborazzi {
    outputDir.set(file("src/test/screenshots"))
}

dependencies {
    api(libs.kotlinx.datetime)

    testImplementation(project(":core:testing"))
    testImplementation(libs.bundles.unit.test)
    testImplementation(libs.bundles.robolectric.test)
}
