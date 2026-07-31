package com.aparna.knitrowcounter.data

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
// Explicit import works around a known kotlinx.coroutines Native/JVM member-vs-extension
// resolution bug (Dispatchers.IO resolves to an inaccessible internal member without this):
// https://github.com/Kotlin/kotlinx.coroutines/issues/3923
import kotlinx.coroutines.IO

@Database(entities = [Project::class, Counter::class], version = 1, exportSchema = true)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun counterDao(): CounterDao
}

/** Filled in by the Room KSP compiler plugin per target — no hand-written body. */
@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase>

const val DATABASE_NAME = "knit-row-counter.db"

/**
 * Android needs a `Context` to locate the database file; iOS needs `NSHomeDirectory()`. Since
 * expect/actual requires matching signatures, the platform difference lives in the constructor of
 * this factory rather than in a plain top-level function.
 */
expect class DatabaseBuilderFactory {
    fun create(): RoomDatabase.Builder<AppDatabase>
}

fun DatabaseBuilderFactory.buildDatabase(): AppDatabase =
    create()
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
