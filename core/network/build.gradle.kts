plugins {
    id("easypick.android.library")
    id("easypick.hilt")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.mohammeduzair.easypick.core.network"
    buildFeatures.buildConfig = true
}

dependencies {
    api(project(":core:domain"))
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    api(platform(libs.okhttp.bom))
    api(libs.okhttp.core)
    implementation(libs.bundles.network)

    testImplementation(project(":core:mockapi"))
    testImplementation(project(":core:testclock"))
    testImplementation(libs.bundles.unit.test)
    testImplementation(libs.okhttp.mockwebserver.junit4)
}

// The tests read the static API files, so a change there has to run them again.
tasks.withType<Test>().configureEach {
    inputs.dir(rootProject.file("mock-api/v1")).withPathSensitivity(PathSensitivity.RELATIVE)
}
