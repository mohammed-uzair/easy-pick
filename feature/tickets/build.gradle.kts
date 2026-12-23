plugins {
    id("easypick.android.feature")
}

android {
    namespace = "com.mohammeduzair.easypick.feature.tickets"
}

dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(libs.coil.compose)
}
