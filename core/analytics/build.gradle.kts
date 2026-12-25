plugins {
    id("easypick.android.library")
    id("easypick.hilt")
}

// Empty without a token, and the app then has no Mixpanel tracker.
val mixpanelToken =
    providers
        .gradleProperty("MIXPANEL_TOKEN")
        .orElse(providers.environmentVariable("MIXPANEL_TOKEN"))
        .orElse("")

android {
    namespace = "com.mohammeduzair.easypick.core.analytics"
    buildFeatures.buildConfig = true
    defaultConfig {
        buildConfigField("String", "MIXPANEL_TOKEN", "\"${mixpanelToken.get()}\"")
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:common"))
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.mixpanel.android)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.timber)

    testImplementation(libs.bundles.unit.test)
    testImplementation(libs.mockk)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.bundles.robolectric.test)
}
