package com.mohammeduzair.easypick.core.data

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.mohammeduzair.easypick.core.database.EasyPickDatabase
import com.mohammeduzair.easypick.core.domain.Outcome
import com.mohammeduzair.easypick.core.model.Depot
import com.mohammeduzair.easypick.core.network.DepotRemoteDataSource

internal fun inMemoryDatabase(): EasyPickDatabase =
    Room
        .inMemoryDatabaseBuilder<EasyPickDatabase>(ApplicationProvider.getApplicationContext<Context>())
        .setDriver(AndroidSQLiteDriver()) // see DepotDaoTest in :core:database
        .build()

internal class FakeDepotRemoteDataSource : DepotRemoteDataSource {
    var depotsResult: Outcome<List<Depot>> = Outcome.Success(emptyList())
    var selectResult: Outcome<Unit> = Outcome.Success(Unit)
    val selected = mutableListOf<String>()

    override suspend fun depots() = depotsResult

    override suspend fun select(code: String): Outcome<Unit> {
        selected += code
        return selectResult
    }
}

internal class RecordingScheduler : SelectionScheduler {
    val scheduled = mutableListOf<String>()

    override fun schedule(depotCode: String) {
        scheduled += depotCode
    }
}
