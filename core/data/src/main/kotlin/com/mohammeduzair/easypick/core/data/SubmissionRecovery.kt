package com.mohammeduzair.easypick.core.data

import com.mohammeduzair.easypick.core.database.EasyPickDatabase
import com.mohammeduzair.easypick.core.domain.SubmissionState
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** The process can die between storing a submission and scheduling its work, which then never runs. */
interface SubmissionRecovery {
    /** Schedules every submission that is still to be sent and has no work. */
    suspend fun rescheduleLost()
}

internal class DefaultSubmissionRecovery
    @Inject
    constructor(
        private val database: EasyPickDatabase,
        private val scheduler: SubmissionScheduler,
    ) : SubmissionRecovery {
        override suspend fun rescheduleLost() {
            database
                .pendingSubmissionDao()
                .observeAll()
                .first()
                // A failed one waits for the picker to try again.
                .filter { it.state == SubmissionState.PENDING && !scheduler.isScheduled(it.routeNumber) }
                .forEach { scheduler.schedule(it.routeNumber) }
        }
    }
