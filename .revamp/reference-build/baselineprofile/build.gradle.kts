plugins {
    id("easypick.android.test")
    alias(libs.plugins.androidx.baselineprofile)
}

android {
    namespace = "com.mohammeduzair.easypick.baselineprofile"
    defaultConfig { minSdk = 28 }
    targetProjectPath = ":app"
}

baselineProfile { useConnectedDevices = true }

// Flavors and build types change the application id, so the tests are told which one they drive.
androidComponents {
    onVariants { variant ->
        val loader = variant.artifacts.getBuiltArtifactsLoader()
        variant.instrumentationRunnerArguments.put(
            "targetAppId",
            variant.testedApks.map { loader.load(it)!!.applicationId },
        )
    }
}

dependencies {
    implementation(libs.androidx.benchmark.macro.junit4)
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.test.uiautomator)
}
