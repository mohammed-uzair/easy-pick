plugins {
    id("easypick.android.library")
    id("easypick.hilt")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.mohammeduzair.easypick.core.datastore"
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:domain"))
    implementation(project(":core:common"))
    implementation(libs.androidx.datastore)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.timber)

    testImplementation(libs.bundles.unit.test)
}
