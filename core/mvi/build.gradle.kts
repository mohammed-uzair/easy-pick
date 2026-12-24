plugins {
    id("easypick.android.library")
    id("easypick.android.compose")
}

android {
    namespace = "com.mohammeduzair.easypick.core.mvi"
}

dependencies {
    implementation(libs.bundles.lifecycle.compose)
    debugImplementation(libs.leakcanary.objectwatcher)

    testImplementation(libs.bundles.unit.test)
}
