package com.mohammeduzair.easypick.core.data

import com.mohammeduzair.easypick.core.model.AppSettings
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock

/**
 * Keeps what was asked for one work day from being stored while, or after, the day changes. A new day
 * has the same route numbers, so old rows would pass for new ones. No request is made under that lock.
 */
@Singleton
internal class WorkDayGuard
    @Inject
    constructor(
        private val settings: CachedSettings,
        private val clock: Clock,
        private val zone: TimeZone,
    ) {
        private val writes = Mutex()

        /** A request that frees a route's lock and one that takes it must not be on their way together. */
        val routeLocks = Mutex()

        suspend fun current(): WorkDay = settings.current().workDay(clock, zone)

        fun dayOf(
            depotCode: String,
            salesDate: LocalDate?,
        ): WorkDay = AppSettings(depotCode, salesDate).workDay(clock, zone)

        /** For the change of the work day itself: nothing else is written meanwhile. */
        suspend fun <T> change(block: suspend () -> T): T = writes.withLock { block() }

        /** Null means the work day is no longer [day], so nothing was written. */
        suspend fun <T : Any> writeFor(
            day: WorkDay,
            write: suspend () -> T,
        ): T? = writes.withLock { if (current() == day) write() else null }
    }
