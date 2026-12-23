plugins {
    id("easypick.android.library")
    id("easypick.android.compose")
}

android {
    namespace = "com.mohammeduzair.easypick.core.mvi"
}

dependencies {
    implementation(libs.bundles.lifecycle.compose)

    testImplementation(libs.bundles.unit.test)
}
