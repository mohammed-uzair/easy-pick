plugins {
    id("easypick.android.library")
    id("easypick.hilt")
}

android {
    namespace = "com.mohammeduzair.easypick.core.common"
}

dependencies {
    api(libs.kotlinx.datetime)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.bundles.unit.test)
}
