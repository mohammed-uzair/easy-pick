plugins {
    id("easypick.android.library")
    id("easypick.android.compose")
    id("easypick.hilt")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.mohammeduzair.easypick.core.navigation"
}

dependencies {
    api(libs.androidx.navigation3.runtime)
    implementation(libs.bundles.navigation3)

    testImplementation(libs.bundles.unit.test)
    testImplementation(libs.kotlinx.serialization.json)
}
