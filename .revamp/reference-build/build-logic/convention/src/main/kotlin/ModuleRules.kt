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
private val contracts = setOf(":core:model", ":core:domain", ":core:common")
private val feature =
    contracts + setOf(":core:mvi", ":core:navigation", ":core:designsystem", ":core:ui", ":core:analytics")

/** Which module may use which. A module without an entry fails the build, so new modules need a decision. */
private val rules: Map<String, Set<String>> =
    mapOf(
        ":app" to setOf(ANY),
        ":baselineprofile" to setOf(":app"),
        ":core:model" to emptySet(),
        ":core:common" to setOf(":core:model"),
        ":core:domain" to setOf(":core:model"),
        ":core:mvi" to setOf(":core:model", ":core:common"),
        ":core:navigation" to setOf(":core:model", ":core:common"),
        ":core:designsystem" to setOf(":core:model", ":core:common"),
        ":core:analytics" to setOf(":core:model", ":core:common"),
        ":core:scanner" to setOf(":core:model", ":core:common", ":core:designsystem"),
        ":core:ui" to setOf(":core:model", ":core:domain", ":core:designsystem"),
        ":core:network" to contracts,
        ":core:database" to contracts,
        ":core:datastore" to contracts,
        ":core:network-fake" to contracts + ":core:network",
        ":core:data" to contracts + setOf(":core:network", ":core:database", ":core:datastore", ":core:analytics"),
        ":core:testing" to setOf(ANY),
        ":feature:picking" to feature + ":core:scanner",
        ":feature:routes" to feature + ":core:scanner",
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
        if (ANY in allowed.get()) return
        val forbidden = declared.get() - allowed.get()
        if (forbidden.isNotEmpty()) {
            throw GradleException("${module.get()} must not depend on ${forbidden.sorted().joinToString()}")
        }
    }
}

internal fun Project.registerModuleRules() {
    val modulePath = path
    val declaredModules =
        provider {
            configurations
                .filter { config ->
                    val name = config.name.lowercase()
                    "test" !in name && (name.endsWith("implementation") || name.endsWith("api"))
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
