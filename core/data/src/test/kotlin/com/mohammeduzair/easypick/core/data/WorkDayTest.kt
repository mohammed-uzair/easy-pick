package com.mohammeduzair.easypick.core.data

import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.testclock.TEST_ZONE
import com.mohammeduzair.easypick.core.testclock.TestClock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZoneContext
import org.junit.Test
import kotlin.time.Instant

class WorkDayTest {
    private val clock = TestClock(Instant.parse("2026-12-23T23:30:00Z"))

    @Test
    fun `a work day without a sales date is today in the zone`() {
        val dubai = TimeZoneContext.System.get("Asia/Dubai")

        assertThat(AppSettings().workDay(clock, dubai).date).isEqualTo(LocalDate.parse("2026-12-24"))
        assertThat(AppSettings().workDay(clock, TEST_ZONE).date).isEqualTo(LocalDate.parse("2026-12-23"))
    }
}
