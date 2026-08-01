package com.aparna.knitrowcounter.data

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.platform.app.InstrumentationRegistry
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
}
