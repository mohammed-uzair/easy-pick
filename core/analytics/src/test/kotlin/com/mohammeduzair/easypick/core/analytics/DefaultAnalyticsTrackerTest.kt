package com.mohammeduzair.easypick.core.analytics

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import timber.log.Timber

class DefaultAnalyticsTrackerTest {
    private val choice = MutableSharedFlow<Boolean>(replay = 1)
    private val consent =
        object : AnalyticsConsent {
            override val granted: Flow<Boolean> = choice
        }
    private val log = RecordingTree()
    private val first = FakeBackend()
    private val second = FakeBackend()

    @Before
    fun plantLog() = Timber.plant(log)

    @After
    fun uprootLog() = Timber.uproot(log)

    private fun TestScope.tracker(vararg others: TrackerBackend) =
        DefaultAnalyticsTracker(
            listOf(LogBackend(), *others),
            consent,
            CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)),
        )

    @Test
    fun `nothing leaves the device while the choice is unknown`() =
        runTest {
            val tracker = tracker(first)

            tracker.track(AnalyticsEvent.AppOpened)

            assertThat(first.sent).isEmpty()
            assertThat(log.messages).containsExactly("Event app_opened {}")
        }

    @Test
    fun `an event from before the choice is read is sent once it is granted`() =
        runTest {
            val tracker = tracker(first)
            tracker.track(AnalyticsEvent.AppOpened)

            choice.emit(true)

            assertThat(first.sent).containsExactly("app_opened")
            assertThat(log.messages).hasSize(1)
        }

    @Test
    fun `an event from before the choice is read is dropped when it is refused`() =
        runTest {
            val tracker = tracker(first)
            tracker.track(AnalyticsEvent.AppOpened)

            choice.emit(false)
            choice.emit(true)

            assertThat(first.sent).isEmpty()
        }

    @Test
    fun `nothing leaves the device without consent`() =
        runTest {
            val tracker = tracker(first)
            choice.emit(false)

            tracker.track(AnalyticsEvent.AppOpened)

            assertThat(first.enabled).isFalse()
            assertThat(first.sent).isEmpty()
            assertThat(log.messages).hasSize(1)
        }

    @Test
    fun `with consent every backend gets the event`() =
        runTest {
            val tracker = tracker(first, second)
            choice.emit(true)

            tracker.track(AnalyticsEvent.AppOpened)

            assertThat(first.enabled).isTrue()
            assertThat(second.enabled).isTrue()
            assertThat(first.sent).containsExactly("app_opened")
            assertThat(second.sent).containsExactly("app_opened")
            assertThat(log.messages).hasSize(1)
        }

    @Test
    fun `withdrawn consent stops every remote backend`() =
        runTest {
            val tracker = tracker(first, second)
            choice.emit(true)
            choice.emit(false)

            tracker.track(AnalyticsEvent.AppOpened)

            assertThat(first.enabled).isFalse()
            assertThat(second.enabled).isFalse()
            assertThat(first.sent).isEmpty()
            assertThat(second.sent).isEmpty()
            assertThat(log.messages).hasSize(1)
        }

    @Test
    fun `the log works alone`() =
        runTest {
            val tracker = tracker()
            choice.emit(true)

            tracker.track(AnalyticsEvent.RouteOpened(3))

            assertThat(log.messages).containsExactly("Event route_opened {route_number=3}")
        }

    @Test
    fun `no backend is identified without consent`() =
        runTest {
            first.id = "install-1"
            tracker(first, second)

            choice.emit(false)

            assertThat(first.identified).isEmpty()
            assertThat(second.identified).isEmpty()
        }

    @Test
    fun `with consent every backend gets the id before the held events`() =
        runTest {
            second.id = "install-1"
            val tracker = tracker(first, second)
            tracker.track(AnalyticsEvent.AppOpened)

            choice.emit(true)

            assertThat(first.calls).containsExactly("identify install-1", "app_opened").inOrder()
            assertThat(second.calls).containsExactly("identify install-1", "app_opened").inOrder()
        }

    @Test
    fun `no backend is identified when none has an id`() =
        runTest {
            tracker(first, second)

            choice.emit(true)

            assertThat(first.identified).isEmpty()
            assertThat(second.identified).isEmpty()
        }

    private fun DefaultAnalyticsTracker.fillsTarget() = isTreatment(Experiment.PICK_FILL_TARGET)

    @Test
    fun `no variant is read without consent`() =
        runTest {
            first.assigned = "treatment"
            val tracker = tracker(first)

            assertThat(tracker.fillsTarget()).isFalse()
            choice.emit(false)
            assertThat(tracker.fillsTarget()).isFalse()

            assertThat(first.reads).isEqualTo(0)
        }

    @Test
    fun `with consent only the treatment variant is the treatment`() =
        runTest {
            val tracker = tracker(first)
            choice.emit(true)

            first.assigned = "treatment"
            assertThat(tracker.fillsTarget()).isTrue()
            first.assigned = "control"
            assertThat(tracker.fillsTarget()).isFalse()
            first.assigned = null
            assertThat(tracker.fillsTarget()).isFalse()
        }

    @Test
    fun `withdrawn consent ends the treatment`() =
        runTest {
            first.assigned = "treatment"
            val tracker = tracker(first)
            choice.emit(true)
            choice.emit(false)

            assertThat(tracker.fillsTarget()).isFalse()
            assertThat(first.reads).isEqualTo(0)
        }
}
