plugins {
    id("easypick.android.library")
    id("easypick.hilt")
    alias(libs.plugins.kotlin.serialization)
}
android { namespace = "com.mohammeduzair.easypick.core.network" }
dependencies {
    api(project(":core:domain"))
    api(platform(libs.okhttp.bom))
    api(libs.okhttp.core)
    implementation(libs.bundles.network)
    testImplementation(libs.bundles.unit.test)
    testImplementation(libs.okhttp.mockwebserver.junit4)
}
