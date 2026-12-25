plugins {
    id("easypick.android.library")
    id("easypick.android.room")
    id("easypick.hilt")
}

android {
    namespace = "com.mohammeduzair.easypick.core.database"
}

dependencies {
    api(project(":core:model"))
    implementation(project(":core:domain"))
    implementation(project(":core:common"))
    api(libs.androidx.room3.runtime) // the database class is public and extends RoomDatabase

    testImplementation(project(":core:testclock"))
    testImplementation(libs.bundles.unit.test)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.robolectric)
}
