package com.mohammeduzair.easypick.core.database

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.mohammeduzair.easypick.core.model.RouteLock
import com.mohammeduzair.easypick.core.model.RouteStatus
import kotlinx.coroutines.flow.Flow

/** The server row with the status and lock of the override, where there is one. */
private const val SELECT_ROUTES = """
    SELECT r.number, r.name, r.nameArabic, r.groups, r.productCount,
        COALESCE(o.status, r.status) AS status,
        COALESCE(o.lock, r.lock) AS lock
    FROM routes r
    LEFT JOIN route_overrides o ON o.routeNumber = r.number
"""

@Dao
interface RouteDao {
    @Query("$SELECT_ROUTES ORDER BY r.number")
    fun observeAll(): Flow<List<RouteEntity>>

    @Query("$SELECT_ROUTES WHERE r.number = :number")
    fun observe(number: Int): Flow<RouteEntity?>

    @Query("$SELECT_ROUTES WHERE r.number = :number")
    suspend fun find(number: Int): RouteEntity?

    /** Not `@Insert(onConflict = REPLACE)`: that deletes the old row first, and its products with it. */
    @Upsert
    suspend fun upsertAll(routes: List<RouteEntity>)

    @Query("DELETE FROM routes WHERE number NOT IN (:keep)")
    suspend fun deleteMissing(keep: List<Int>)

    /** An empty list is a valid answer from the server and clears the table. */
    @Transaction
    suspend fun replaceAll(routes: List<RouteEntity>) {
        upsertAll(routes)
        deleteMissing(routes.map { it.number })
    }

    @Query("UPDATE routes SET status = :status, lock = :lock WHERE number = :number")
    suspend fun updateStatus(
        number: Int,
        status: RouteStatus,
        lock: RouteLock,
    )

    @Query("DELETE FROM routes")
    suspend fun deleteAll()
}
