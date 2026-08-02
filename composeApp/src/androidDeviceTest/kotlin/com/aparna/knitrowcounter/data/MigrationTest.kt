package com.aparna.knitrowcounter.data

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File

@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val testDbFile: File
        get() = InstrumentationRegistry.getInstrumentation().targetContext
            .getDatabasePath("migration-test.db")

    // MigrationTestHelper doesn't delete a leftover db file from a prior test run that used the
    // same name, so a stale file (e.g. left at schema v3 by another test in this class) makes the
    // next test's createDatabase(1) demand a bogus 3->1 downgrade path. Force a clean slate.
    @Before
    fun deleteStaleDatabaseFiles() {
        val base = testDbFile
        File(base.path).delete()
        File(base.path + "-wal").delete()
        File(base.path + "-shm").delete()
        File(base.path + "-journal").delete()
    }

    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation = InstrumentationRegistry.getInstrumentation(),
        file = testDbFile,
        driver = BundledSQLiteDriver(),
        databaseClass = AppDatabase::class,
    )

    @Test
    fun migrate1To2_preservesExistingRows() {
        helper.createDatabase(1).apply {
            execSQL("INSERT INTO project (id, name) VALUES (1, 'Sweater')")
            execSQL("INSERT INTO counter (id, projectId, label, value) VALUES (1, 1, 'Row', 42)")
            close()
        }

        val migrated = helper.runMigrationsAndValidate(2, listOf(MIGRATION_1_2))

        migrated.prepare("SELECT name, createdAt FROM project WHERE id = 1").use { stmt ->
            check(stmt.step())
            check(stmt.getText(0) == "Sweater")
            check(stmt.getLong(1) == 0L)
        }

        migrated.prepare("SELECT label, value, sortOrder, step, target FROM counter WHERE id = 1").use { stmt ->
            check(stmt.step())
            check(stmt.getText(0) == "Row")
            check(stmt.getLong(1) == 42L)
            check(stmt.getLong(2) == 0L)
            check(stmt.getLong(3) == 1L)
            check(stmt.isNull(4))
        }
        migrated.close()
    }

    @Test
    fun migrate2To3_preservesExistingRowsAndCreatesPatternTables() {
        helper.createDatabase(2).apply {
            execSQL(
                "INSERT INTO project (id, name, createdAt, lastOpenedAt, notes) " +
                    "VALUES (1, 'Sweater', 100, 200, 'test notes')",
            )
            execSQL(
                "INSERT INTO counter (id, projectId, label, value, sortOrder, step, target) " +
                    "VALUES (1, 1, 'Row', 42, 0, 1, NULL)",
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(3, listOf(MIGRATION_2_3))

        migrated.prepare(
            "SELECT name, createdAt, ravelryPatternId, ravelryPatternName, ravelryProjectId, photoPath " +
                "FROM project WHERE id = 1",
        ).use { stmt ->
            check(stmt.step())
            check(stmt.getText(0) == "Sweater")
            check(stmt.getLong(1) == 100L)
            check(stmt.isNull(2))
            check(stmt.isNull(3))
            check(stmt.isNull(4))
            check(stmt.isNull(5))
        }

        migrated.prepare("SELECT label, value FROM counter WHERE id = 1").use { stmt ->
            check(stmt.step())
            check(stmt.getText(0) == "Row")
            check(stmt.getLong(1) == 42L)
        }

        // New pattern tables must exist and accept inserts respecting their FK/unique constraints.
        migrated.execSQL(
            "INSERT INTO pattern_asset (id, projectId, kind, localPath, pageCount, addedAt) " +
                "VALUES (1, 1, 'PDF', '/tmp/x.pdf', 3, 500)",
        )
        migrated.execSQL(
            "INSERT INTO chart_calibration (id, assetId, page, gridTopPx, gridBottomPx, rowCount, bottomIsRowOne, detected) " +
                "VALUES (1, 1, 0, 10.0, 200.0, 12, 1, 1)",
        )
        migrated.execSQL(
            "INSERT INTO row_mapping (id, assetId, page, rowNumber, lineRectTop, lineRectBottom) " +
                "VALUES (1, 1, 0, 1, 5.0, 20.0)",
        )

        migrated.prepare("SELECT kind, localPath, pageCount FROM pattern_asset WHERE id = 1").use { stmt ->
            check(stmt.step())
            check(stmt.getText(0) == "PDF")
            check(stmt.getText(1) == "/tmp/x.pdf")
            check(stmt.getLong(2) == 3L)
        }
        migrated.prepare("SELECT rowCount, detected FROM chart_calibration WHERE id = 1").use { stmt ->
            check(stmt.step())
            check(stmt.getLong(0) == 12L)
            check(stmt.getLong(1) == 1L)
        }
        migrated.prepare("SELECT rowNumber FROM row_mapping WHERE id = 1").use { stmt ->
            check(stmt.step())
            check(stmt.getLong(0) == 1L)
        }

        migrated.close()
    }

    @Test
    fun migrate3To4_dedupesRowMappingsAndAddsUniqueIndex() {
        helper.createDatabase(3).apply {
            execSQL(
                "INSERT INTO project (id, name, createdAt, lastOpenedAt) VALUES (1, 'Sweater', 100, 200)",
            )
            execSQL(
                "INSERT INTO pattern_asset (id, projectId, kind, localPath, pageCount, addedAt) " +
                    "VALUES (1, 1, 'PDF', '/tmp/x.pdf', 3, 500)",
            )
            // Two rows for the same (assetId, page, rowNumber) - simulates the pre-fix duplicate-
            // insert race (finding #10). The migration must collapse these to one on upgrade,
            // since a UNIQUE index can't be created over rows that already violate it.
            execSQL(
                "INSERT INTO row_mapping (id, assetId, page, rowNumber, lineRectTop, lineRectBottom) " +
                    "VALUES (1, 1, 0, 1, 5.0, 20.0)",
            )
            execSQL(
                "INSERT INTO row_mapping (id, assetId, page, rowNumber, lineRectTop, lineRectBottom) " +
                    "VALUES (2, 1, 0, 1, 5.0, 20.0)",
            )
            execSQL(
                "INSERT INTO row_mapping (id, assetId, page, rowNumber, lineRectTop, lineRectBottom) " +
                    "VALUES (3, 1, 0, 2, 30.0, 45.0)",
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(4, listOf(MIGRATION_3_4))

        migrated.prepare("SELECT COUNT(*) FROM row_mapping WHERE assetId = 1 AND page = 0 AND rowNumber = 1").use { stmt ->
            check(stmt.step())
            check(stmt.getLong(0) == 1L) // duplicate collapsed to one row
        }
        migrated.prepare("SELECT COUNT(*) FROM row_mapping").use { stmt ->
            check(stmt.step())
            check(stmt.getLong(0) == 2L) // rows 1 and 2 remain, the duplicate is gone
        }

        // The unique index must now reject a genuine duplicate insert.
        var rejected = false
        try {
            migrated.execSQL(
                "INSERT INTO row_mapping (id, assetId, page, rowNumber, lineRectTop, lineRectBottom) " +
                    "VALUES (4, 1, 0, 1, 99.0, 100.0)",
            )
        } catch (e: Exception) {
            rejected = true
        }
        check(rejected) { "expected the unique (assetId, page, rowNumber) index to reject this insert" }

        migrated.close()
    }
}
