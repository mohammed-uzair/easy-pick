package com.mohammeduzair.easypick.core.testclock

import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Instant

/** The moment a test clock starts at. */
val TEST_NOW: Instant = Instant.parse("2026-12-23T10:00:00Z")

val TEST_ZONE: TimeZone = TimeZone.UTC

/** Stands still until a test assigns [now], and tells a test when the time is read. */
class TestClock(
    var now: Instant = TEST_NOW,
) : Clock {
    var onRead: () -> Unit = {}

    override fun now(): Instant {
        onRead()
        return now
    }
}
