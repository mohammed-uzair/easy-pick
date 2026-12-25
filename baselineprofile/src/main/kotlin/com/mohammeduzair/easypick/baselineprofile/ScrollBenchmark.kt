package com.mohammeduzair.easypick.baselineprofile

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val ITERATIONS = 10

/** Frame times of the two long lists, without compiled code and with the baseline profile. */
@RunWith(AndroidJUnit4::class)
class ScrollBenchmark {
    @get:Rule val rule = MacrobenchmarkRule()

    @Test
    fun routesWithoutProfile() = measure(CompilationMode.None()) { openRoutes() }

    @Test
    fun routesWithProfile() = measure(CompilationMode.Partial(BaselineProfileMode.Require)) { openRoutes() }

    @Test
    fun productsWithoutProfile() = measureProducts(CompilationMode.None())

    @Test
    fun productsWithProfile() = measureProducts(CompilationMode.Partial(BaselineProfileMode.Require))

    private fun measureProducts(compilationMode: CompilationMode) =
        holdingRoute { claim ->
            measure(compilationMode) {
                openRoutes()
                claim()
            }
        }

    private fun measure(
        compilationMode: CompilationMode,
        openList: MacrobenchmarkScope.() -> Unit,
    ) = rule.measureRepeated(
        packageName = targetAppId(),
        metrics = listOf(FrameTimingMetric()),
        compilationMode = compilationMode,
        iterations = ITERATIONS,
        setupBlock = {
            // A running app resumes where the last iteration left it, and the products have no tabs.
            killProcess()
            skipOnboarding()
            openList()
        },
    ) {
        scrollList()
    }
}
