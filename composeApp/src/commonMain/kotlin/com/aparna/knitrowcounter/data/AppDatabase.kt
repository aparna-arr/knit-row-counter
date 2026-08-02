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

@Database(
    entities = [
        Project::class,
        Counter::class,
        PatternAsset::class,
        ChartCalibration::class,
        RowMapping::class,
    ],
    version = 4,
    exportSchema = true,
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun counterDao(): CounterDao
    abstract fun patternDao(): PatternDao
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

/**
 * v2 -> v3: adds Ravelry pattern/project linking to [Project] and the pattern-rendering tables
 * (PatternAsset, ChartCalibration, RowMapping) — see plan Phase D1. All new Project columns are
 * nullable (no existing project has a linked pattern yet), so no backfill is needed.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE project ADD COLUMN ravelryPatternId INTEGER")
        connection.execSQL("ALTER TABLE project ADD COLUMN ravelryPatternName TEXT")
        connection.execSQL("ALTER TABLE project ADD COLUMN ravelryProjectId INTEGER")
        connection.execSQL("ALTER TABLE project ADD COLUMN photoPath TEXT")

        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `pattern_asset` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `projectId` INTEGER NOT NULL,
                `kind` TEXT NOT NULL,
                `localPath` TEXT NOT NULL,
                `pageCount` INTEGER NOT NULL,
                `addedAt` INTEGER NOT NULL,
                FOREIGN KEY(`projectId`) REFERENCES `project`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_pattern_asset_projectId` ON `pattern_asset` (`projectId`)",
        )

        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `chart_calibration` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `assetId` INTEGER NOT NULL,
                `page` INTEGER NOT NULL,
                `gridTopPx` REAL NOT NULL,
                `gridBottomPx` REAL NOT NULL,
                `rowCount` INTEGER NOT NULL,
                `bottomIsRowOne` INTEGER NOT NULL,
                `detected` INTEGER NOT NULL,
                FOREIGN KEY(`assetId`) REFERENCES `pattern_asset`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_chart_calibration_assetId_page` ON `chart_calibration` (`assetId`, `page`)",
        )

        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `row_mapping` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `assetId` INTEGER NOT NULL,
                `page` INTEGER NOT NULL,
                `rowNumber` INTEGER NOT NULL,
                `lineRectTop` REAL NOT NULL,
                `lineRectBottom` REAL NOT NULL,
                FOREIGN KEY(`assetId`) REFERENCES `pattern_asset`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_row_mapping_assetId_page` ON `row_mapping` (`assetId`, `page`)",
        )
    }
}

/**
 * v3 -> v4: adds a UNIQUE(assetId, page, rowNumber) index to row_mapping (2026-08-01 audit finding
 * #10) - see [RowMapping]'s doc comment for the duplicate-insert race this closes. A UNIQUE index
 * can't be created over rows that already violate it, so this first de-dupes any row_mapping rows
 * a pre-migration install may have accumulated (keeping the lowest `id` of each duplicate group).
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "DELETE FROM row_mapping WHERE id NOT IN " +
                "(SELECT MIN(id) FROM row_mapping GROUP BY assetId, page, rowNumber)",
        )
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_row_mapping_assetId_page_rowNumber` " +
                "ON `row_mapping` (`assetId`, `page`, `rowNumber`)",
        )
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
        .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
