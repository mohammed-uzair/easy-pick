package com.mohammeduzair.easypick.core.database

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import kotlinx.datetime.LocalDate

/** The steps of the user's work that touch several tables. Each one happens completely or not at all. */
@Dao
abstract class WorkDao internal constructor(
    private val database: EasyPickDatabase,
) {
    /** The status from before the first claim is kept, so that claiming again doesn't lose it. */
    @Transaction
    open suspend fun claim(
        routeNumber: Int,
        depotCode: String,
        salesDate: LocalDate,
    ) {
        val overrides = database.routeOverrideDao()
        val statusBefore =
            overrides.find(routeNumber)?.statusBeforeClaim ?: database.routeDao().find(routeNumber)?.status
        overrides.upsert(
            RouteOverrideEntity(
                routeNumber = routeNumber,
                depotCode = depotCode,
                salesDate = salesDate,
                status = RouteStatus.SERVING,
                lock = RouteLock.HELD_BY_ME,
                statusBeforeClaim = statusBefore,
            ),
        )
    }

    /** The server accepted [sent] for [submission] and answered with [status]. */
    @Transaction
    open suspend fun completeSubmission(
        submission: PendingSubmissionEntity,
        status: RouteStatus,
        sent: List<SubmittedPickEntity>,
    ) {
        val routeNumber = submission.routeNumber
        database.routeOverrideDao().upsert(
            RouteOverrideEntity(
                routeNumber = routeNumber,
                depotCode = submission.depotCode,
                salesDate = submission.salesDate,
                status = status,
                lock = RouteLock.FREE,
                statusBeforeClaim = null,
            ),
        )
        database.submittedPickDao().upsertAll(sent)
        sent.forEach {
            database.pickDao().deleteIfUnchanged(routeNumber, it.productNumber, it.crates, it.pieces)
        }
        database.pendingSubmissionDao().deleteIfCreatedAt(routeNumber, submission.createdAt)
        database.savedPaperDao().upsert(SavedPaperEntity(submission.salesDate, routeNumber, sheets = 1))
    }

    /** Drops what was not sent and gives the claim back. A route that is not claimed keeps its status. */
    @Transaction
    open suspend fun discard(routeNumber: Int) {
        database.pickDao().clearRoute(routeNumber)
        database.pendingSubmissionDao().delete(routeNumber)
        val overrides = database.routeOverrideDao()
        val claim = overrides.find(routeNumber)?.takeIf { it.lock == RouteLock.HELD_BY_ME } ?: return
        val statusBefore = claim.statusBeforeClaim
        if (statusBefore == null) {
            overrides.delete(routeNumber)
        } else {
            overrides.upsert(claim.copy(status = statusBefore, lock = RouteLock.FREE, statusBeforeClaim = null))
        }
    }

    /** Forgets what the user did on any other depot or sales date. */
    @Transaction
    open suspend fun deleteOtherWorkDays(
        depotCode: String,
        salesDate: LocalDate,
    ) {
        database.routeOverrideDao().deleteOtherWorkDays(depotCode, salesDate)
        database.submittedPickDao().deleteOtherWorkDays(depotCode, salesDate)
    }

    /** Everything of the current depot and sales date. The saved papers stay, they are history. */
    @Transaction
    open suspend fun clearWorkDay() {
        database.routeDao().deleteAll()
        database.routeOverrideDao().deleteAll()
        database.pickDao().deleteAll()
        database.submittedPickDao().deleteAll()
        database.pendingSubmissionDao().deleteAll()
    }

    @Query("SELECT EXISTS(SELECT 1 FROM picks) OR EXISTS(SELECT 1 FROM pending_submissions)")
    abstract suspend fun hasUnsentPicks(): Boolean

    /** Routes with picks, a pending submission or a lock of this device. */
    @Query(
        """
        SELECT routeNumber FROM picks
        UNION SELECT routeNumber FROM pending_submissions
        UNION SELECT routeNumber FROM route_overrides WHERE lock = 'HELD_BY_ME'
        UNION SELECT number FROM routes
            WHERE lock = 'HELD_BY_ME' AND number NOT IN (SELECT routeNumber FROM route_overrides)
        ORDER BY routeNumber
        """,
    )
    abstract suspend fun routeNumbersInUse(): List<Int>
}
