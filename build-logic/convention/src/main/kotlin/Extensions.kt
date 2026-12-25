import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.tasks.testing.AbstractTestTask
import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.int(alias: String): Int = findVersion(alias).get().requiredVersion.toInt()

internal fun VersionCatalog.lib(alias: String) = findLibrary(alias).get()

internal fun VersionCatalog.bundle(alias: String) = findBundle(alias).get()

/** Shared by every module with tests. */
internal fun Project.configureTestTasks() {
    tasks.withType<AbstractTestTask>().configureEach {
        // Gradle 9 fails a test task that finds no tests; modules without tests would break the build.
        failOnNoDiscoveredTests.set(false)
        // Show the assertion message in the console, not only the line it came from.
        testLogging.exceptionFormat = TestExceptionFormat.FULL
    }
    // Without it a test JVM takes the zone of the machine it runs on.
    tasks.withType<Test>().configureEach { systemProperty("user.timezone", "UTC") }
}

/** Android Lint runs from its own classpath, which a constraint on the module doesn't reach. */
private fun Project.constrainLintTool() {
    val vulnerable = listOf("bouncycastle-pkix", "bouncycastle-provider", "commons-lang3", "httpclient")
    configurations.matching { it.name == "androidLintTool" }.configureEach {
        // A configuration has its own `dependencies`, so the project's are named in full.
        vulnerable.forEach { this@constrainLintTool.dependencies.constraints.add(name, libs.lib(it)) }
    }
}

/** Shared by application, library and test modules. AGP 9: CommonExtension has no type parameters. */
internal fun Project.configureAndroid(extension: CommonExtension) {
    val catalog = libs
    val target = JvmTarget.fromTarget(catalog.findVersion("jvmTarget").get().requiredVersion)
    extension.apply {
        compileSdk {
            version =
                release(catalog.int("compileSdk")) {
                    minorApiLevel = catalog.int("compileSdkMinor")
                }
        }
        // AGP 9 removed the block methods from CommonExtension: use the getter + apply.
        defaultConfig.apply {
            minSdk = catalog.int("minSdk")
            testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
        compileOptions.apply {
            sourceCompatibility = JavaVersion.toVersion(target.target)
            targetCompatibility = JavaVersion.toVersion(target.target)
        }
        testOptions.unitTests.isIncludeAndroidResources = true
        lint.apply {
            warningsAsErrors = true
            abortOnError = true
            checkDependencies = false
            // Dependabot reports new versions. A release on a Monday must not break the build.
            disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi")
        }
    }
    // Gradle 9 fails a test task that finds no tests; modules without tests would break `testDebugUnitTest`.
    configureTestTasks()
    // Only raises the version where Robolectric already brings the library; a constraint adds nothing by itself.
    // On implementation so it reaches every classpath, including :core:testing, which exports Robolectric.
    dependencies.constraints.add("implementation", catalog.lib("bouncycastle-provider"))
    // Same for Guava, which Firebase, CameraX and coroutines bring at older versions.
    dependencies.constraints.add("implementation", catalog.lib("guava"))
    constrainLintTool()
    // Registered by AGP's built-in Kotlin; no org.jetbrains.kotlin.android plugin.
    extensions.configure<KotlinAndroidProjectExtension> {
        jvmToolchain(catalog.int("jvmToolchain"))
        compilerOptions {
            jvmTarget.set(target)
            freeCompilerArgs.add("-opt-in=kotlinx.coroutines.ExperimentalCoroutinesApi")
        }
    }
}
