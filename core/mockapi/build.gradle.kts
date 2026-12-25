plugins {
    id("easypick.jvm.library")
}

// The server starts with the same data as the static API. As resources the files also reach a test APK.
sourceSets.main { resources.srcDir(rootProject.file("mock-api/v1")) }

dependencies {
    api(project(":core:domain"))
    api(platform(libs.okhttp.bom))
    api(libs.okhttp.mockwebserver)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.bundles.unit.test)
}
