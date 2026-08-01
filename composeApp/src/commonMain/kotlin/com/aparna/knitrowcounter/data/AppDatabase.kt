package com.aparna.knitrowcounter.data

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
// Explicit import works around a known kotlinx.coroutines Native/JVM member-vs-extension
// resolution bug (Dispatchers.IO resolves to an inaccessible internal member without this):
// https://github.com/Kotlin/kotlinx.coroutines/issues/3923
import kotlinx.coroutines.IO

@Database(entities = [Project::class, Counter::class], version = 2, exportSchema = true)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun counterDao(): CounterDao
}

/**
 * v1 -> v2: adds multi-project bookkeeping (Project.createdAt/lastOpenedAt/notes) and
 * per-counter customization (Counter.sortOrder/step/target) — see plan Phase B1. Existing rows
 * default to 0/null for the new columns; `ensureSeeded()` and the project-list UI backfill
 * createdAt/lastOpenedAt on first touch rather than needing a data migration here.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE project ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0")
        connection.execSQL("ALTER TABLE project ADD COLUMN lastOpenedAt INTEGER NOT NULL DEFAULT 0")
        connection.execSQL("ALTER TABLE project ADD COLUMN notes TEXT")
        connection.execSQL("ALTER TABLE counter ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
        connection.execSQL("ALTER TABLE counter ADD COLUMN step INTEGER NOT NULL DEFAULT 1")
        connection.execSQL("ALTER TABLE counter ADD COLUMN target INTEGER")
    }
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
        .addMigrations(MIGRATION_1_2)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
