package com.mohammeduzair.easypick.core.database

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query(
        """
        SELECT p.*,
            COALESCE(k.crates, s.crates) AS pickedCrates,
            COALESCE(k.pieces, s.pieces) AS pickedPieces,
            k.routeNumber IS NULL AND s.routeNumber IS NOT NULL AS sent
        FROM products p
        LEFT JOIN picks k ON k.routeNumber = p.routeNumber AND k.productNumber = p.number
        LEFT JOIN submitted_picks s ON s.routeNumber = p.routeNumber AND s.productNumber = p.number
        WHERE p.routeNumber = :routeNumber
        ORDER BY p.number
        """,
    )
    fun observeWithPicks(routeNumber: Int): Flow<List<ProductWithPick>>

    @Query("SELECT COUNT(*) FROM products WHERE routeNumber = :routeNumber")
    suspend fun count(routeNumber: Int): Int

    @Upsert
    suspend fun upsertAll(products: List<ProductEntity>)

    @Query("DELETE FROM products WHERE routeNumber = :routeNumber AND number NOT IN (:keep)")
    suspend fun deleteMissing(
        routeNumber: Int,
        keep: List<Int>,
    )

    /** [products] is the whole list of the route. */
    @Transaction
    suspend fun replaceForRoute(
        routeNumber: Int,
        products: List<ProductEntity>,
    ) {
        upsertAll(products)
        deleteMissing(routeNumber, products.map { it.number })
    }
}
