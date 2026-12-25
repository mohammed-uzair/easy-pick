# Room 3

## Module build file
`core/database/build.gradle.kts`
```kotlin
dependencies {
    api(project(":core:model"))
    implementation(project(":core:domain"))
    implementation(project(":core:common"))
    api(libs.androidx.room3.runtime) // the database class is public and extends RoomDatabase
```

## Server data and user data
A refresh writes server tables only; what the user did lives in its own table, without a foreign key.

`core/database/src/main/kotlin/com/mohammeduzair/easypick/core/database/RouteOverrideEntity.kt`
```kotlin
/** This device's claim of a route. Reads prefer its status and lock to the ones of [RouteEntity]. */
@Entity(tableName = "route_overrides")
data class RouteOverrideEntity(
    @PrimaryKey val routeNumber: Int,
    val depotCode: String,
    val salesDate: LocalDate,
    val status: RouteStatus,
    val lock: RouteLock,
    /** The status to go back to when a claim is discarded. */
    val statusBeforeClaim: RouteStatus?,
)
```

## DAOs
Reads merge both.

`core/database/src/main/kotlin/com/mohammeduzair/easypick/core/database/RouteDao.kt`
```kotlin
private const val SELECT_ROUTES = """
    SELECT r.number, r.name, r.nameArabic, r.groups, r.productCount,
        COALESCE(o.status, r.status) AS status,
        COALESCE(o.lock, r.lock) AS lock
    FROM routes r
    LEFT JOIN route_overrides o ON o.routeNumber = r.number
"""
```

Upsert, then delete what is missing, in one transaction.

`core/database/src/main/kotlin/com/mohammeduzair/easypick/core/database/RouteDao.kt`
```kotlin
/** Not `@Insert(onConflict = REPLACE)`: that deletes the old row first, and its products with it. */
@Upsert
suspend fun upsertAll(routes: List<RouteEntity>)

@Query("DELETE FROM routes WHERE number NOT IN (:keep)")
suspend fun deleteMissing(keep: List<Int>)

/** An empty list is a valid answer from the server and clears the table. */
@Transaction
suspend fun replaceAll(routes: List<RouteEntity>) {
    upsertAll(routes)
```

Steps across tables are `@Transaction` functions of `WorkDao`.

## Database and Hilt module
`core/database/src/main/kotlin/com/mohammeduzair/easypick/core/database/EasyPickDatabase.kt`
```kotlin
@ColumnTypeConverters(Converters::class)
abstract class EasyPickDatabase : RoomDatabase() {
    abstract fun routeDao(): RouteDao

    abstract fun productDao(): ProductDao
```

`core/database/src/main/kotlin/com/mohammeduzair/easypick/core/database/di/DatabaseModule.kt`
```kotlin
fun database(
    @ApplicationContext context: Context,
): EasyPickDatabase =
    Room
        .databaseBuilder<EasyPickDatabase>(context, "easypick.db")
        .setDriver(BundledSQLiteDriver())
        .build()
```
