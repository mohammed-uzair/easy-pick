plugins {
    id("easypick.android.library")
    id("easypick.hilt")
}

android {
    namespace = "com.mohammeduzair.easypick.core.data"
}

dependencies {
    api(project(":core:domain"))
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation(project(":core:network"))
    implementation(project(":core:database"))
    implementation(project(":core:datastore"))
    implementation(project(":core:analytics"))
    implementation(libs.androidx.exifinterface)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler) // generates the factory of @HiltWorker; hilt-compiler alone does not
    implementation(libs.timber)

    testImplementation(project(":core:testclock"))
    testImplementation(project(":core:testing"))
    testImplementation(project(":core:mockapi"))
    testImplementation(libs.bundles.unit.test)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.bundles.robolectric.test)
    testImplementation(libs.androidx.work.testing)
}
