plugins {
    id("easypick.android.library")
    id("easypick.hilt")
}

android {
    namespace = "com.mohammeduzair.easypick.core.analytics"
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.mixpanel.android)
    implementation(libs.timber)

    testImplementation(libs.bundles.unit.test)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.bundles.robolectric.test)
}
