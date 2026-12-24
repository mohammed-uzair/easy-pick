buildscript {
    // The plugin classpath is not a project configuration, so it is locked on its own.
    configurations.classpath { resolutionStrategy.activateDependencyLocking() }
}
plugins {
    `kotlin-dsl`
}
group = "com.mohammeduzair.easypick.buildlogic"
kotlin { jvmToolchain(25) }
dependencies {
    compileOnly(libs.gradleplugin.android)
    compileOnly(libs.gradleplugin.compose)
    compileOnly(libs.gradleplugin.detekt)
    compileOnly(libs.gradleplugin.kotlin)
    compileOnly(libs.gradleplugin.kover)
    compileOnly(libs.gradleplugin.ksp)
    compileOnly(libs.gradleplugin.roborazzi)
    compileOnly(libs.gradleplugin.room3)
    compileOnly(libs.gradleplugin.spotless)
}
tasks.validatePlugins {
    enableStricterValidation = true
    failOnWarning = true
}
gradlePlugin {
    plugins {
        fun plugin(
            name: String,
            cls: String,
        ) = register(name) {
            id = "easypick.$name"
            implementationClass = cls
        }
        plugin("android.application", "AndroidApplicationConventionPlugin")
        plugin("android.library", "AndroidLibraryConventionPlugin")
        plugin("android.compose", "AndroidComposeConventionPlugin")
        plugin("android.feature", "AndroidFeatureConventionPlugin")
        plugin("android.room", "AndroidRoomConventionPlugin")
        plugin("android.test", "AndroidTestConventionPlugin")
        plugin("jvm.library", "JvmLibraryConventionPlugin")
        plugin("hilt", "HiltConventionPlugin")
        plugin("quality", "QualityConventionPlugin")
    }
}
