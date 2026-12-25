import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import org.gradle.work.DisableCachingByDefault

private const val ANY = "*"
private const val MODEL = ":core:model"
private const val COMMON = ":core:common"
private const val DOMAIN = ":core:domain"
private const val NAVIGATION = ":core:navigation"
private const val DESIGNSYSTEM = ":core:designsystem"
private const val ANALYTICS = ":core:analytics"
private const val TESTING = ":core:testing"
private const val MOCK_API = ":core:mockapi"
private const val TEST_CLOCK = ":core:testclock"

/** Test helpers: no module may ship them, so only test configurations and [TESTING] itself may name them. */
private val testOnly = setOf(TESTING, MOCK_API, TEST_CLOCK)
private val contracts = setOf(MODEL, DOMAIN, COMMON)
private val feature =
    contracts + setOf(":core:mvi", NAVIGATION, DESIGNSYSTEM, ":core:ui", ANALYTICS)

/** Which module may use which. A module without an entry fails the build, so new modules need a decision. */
private val rules: Map<String, Set<String>> =
    mapOf(
        ":app" to setOf(ANY),
        ":baselineprofile" to setOf(":app"),
        MODEL to emptySet(),
        COMMON to setOf(MODEL),
        DOMAIN to setOf(MODEL),
        ":core:mvi" to setOf(MODEL, COMMON),
        NAVIGATION to setOf(MODEL, COMMON),
        DESIGNSYSTEM to setOf(MODEL, COMMON),
        ANALYTICS to setOf(MODEL, COMMON),
        ":core:scanner" to setOf(MODEL, COMMON, DESIGNSYSTEM, NAVIGATION),
        ":core:ui" to setOf(MODEL, DOMAIN, DESIGNSYSTEM),
        ":core:network" to contracts,
        ":core:database" to contracts,
        ":core:datastore" to contracts,
        ":core:data" to contracts + setOf(":core:network", ":core:database", ":core:datastore", ANALYTICS),
        TESTING to setOf(":core:$ANY"),
        MOCK_API to setOf(MODEL, DOMAIN),
        TEST_CLOCK to emptySet(),
    )

private fun allowedFor(path: String): Set<String>? = rules[path] ?: feature.takeIf { path.startsWith(":feature:") }

@DisableCachingByDefault(because = "Compares two small sets")
abstract class CheckModuleDependencies : DefaultTask() {
    @get:Input abstract val module: Property<String>

    @get:Input abstract val known: Property<Boolean>

    @get:Input abstract val allowed: SetProperty<String>

    @get:Input abstract val declared: SetProperty<String>

    @TaskAction
    fun check() {
        if (!known.get()) throw GradleException("${module.get()} has no entry in ModuleRules.kt")
        val mayName = module.get() == TESTING
        val forbidden = declared.get().filter { (it in testOnly && !mayName) || !isAllowed(it) }
        if (forbidden.isNotEmpty()) {
            throw GradleException("${module.get()} must not depend on ${forbidden.sorted().joinToString()}")
        }
    }

    /** An entry ending in [ANY] stands for every module path that starts with what precedes it. */
    private fun isAllowed(dependency: String) =
        allowed.get().any { entry ->
            if (entry.endsWith(ANY)) dependency.startsWith(entry.removeSuffix(ANY)) else dependency == entry
        }
}

private val shippedSuffixes = listOf("implementation", "api", "compileonly", "runtimeonly")

internal fun Project.registerModuleRules() {
    val modulePath = path
    val declaredModules =
        provider {
            configurations
                .filter { config ->
                    val name = config.name.lowercase()
                    "test" !in name && shippedSuffixes.any(name::endsWith)
                }.flatMap { config -> config.dependencies.withType<ProjectDependency>().map { it.path } }
                .toSet()
        }
    tasks.register<CheckModuleDependencies>("checkModuleDependencies") {
        group = "verification"
        description = "Fails when this module uses a module it must not know."
        module.set(modulePath)
        known.set(allowedFor(modulePath) != null)
        allowed.set(allowedFor(modulePath).orEmpty())
        declared.set(declaredModules)
    }
}
