plugins {
    id("easypick.android.library")
    id("easypick.android.compose")
}

android {
    namespace = "com.mohammeduzair.easypick.core.testing"
}

dependencies {
    api(project(":core:model"))
    api(project(":core:domain"))
    api(project(":core:testclock"))
    implementation(project(":core:designsystem"))
    api(libs.bundles.unit.test)
    api(platform(libs.androidx.compose.bom))
    api(libs.bundles.robolectric.test)
}
