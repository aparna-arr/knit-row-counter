package com.aparna.knitrowcounter.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM project ORDER BY lastOpenedAt DESC")
    fun observeProjects(): Flow<List<Project>>

    @Query("SELECT * FROM project WHERE id = :id")
    fun observeProject(id: Long): Flow<Project?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(project: Project): Long

    @Update
    suspend fun update(project: Project)

    @Delete
    suspend fun delete(project: Project)

    @Query("UPDATE project SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("SELECT EXISTS(SELECT 1 FROM project WHERE id = :id)")
    suspend fun exists(id: Long): Boolean

    /** Seeds the default project only if NO project exists yet (any id) - checking "does id=1
     * exist" instead would resurrect a deliberately-deleted default project on every app restart,
     * since a fresh id=1 is free to reuse the moment the row is gone. The WHERE NOT EXISTS check
     * runs as part of the same statement SQLite executes, so two callers racing this at startup
     * (KnitApplication + ProjectListViewModel both call ensureSeeded() independently) can't both
     * see "no project" and both insert - whichever's statement commits first wins, and the second
     * sees the first's row via WHERE NOT EXISTS. */
    @Query(
        """
        INSERT INTO project (id, name, createdAt, lastOpenedAt, notes)
        SELECT :id, :name, :now, :now, NULL
        WHERE NOT EXISTS (SELECT 1 FROM project)
        """,
    )
    suspend fun insertDefaultIfNoProjectExists(id: Long, name: String, now: Long)

    @Query("UPDATE project SET lastOpenedAt = :timestamp WHERE id = :id")
    suspend fun touchLastOpened(id: Long, timestamp: Long)

    @Query(
        """
        UPDATE project SET
            ravelryPatternId = :ravelryPatternId,
            ravelryPatternName = :ravelryPatternName,
            ravelryProjectId = :ravelryProjectId,
            photoPath = :photoPath
        WHERE id = :id
        """,
    )
    suspend fun setRavelryLink(
        id: Long,
        ravelryPatternId: Long?,
        ravelryPatternName: String?,
        ravelryProjectId: Long?,
        photoPath: String?,
    )
}

@Dao
interface CounterDao {
    @Query("SELECT * FROM counter WHERE projectId = :projectId ORDER BY sortOrder, id")
    fun observeCounters(projectId: Long): Flow<List<Counter>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(counter: Counter): Long

    @Delete
    suspend fun delete(counter: Counter)

    @Query("SELECT COUNT(*) FROM counter WHERE projectId = :projectId")
    suspend fun countForProject(projectId: Long): Int

    /** Seeds one default counter only if the project doesn't already have one with this label -
     * same WHERE-NOT-EXISTS-in-the-statement pattern as [ProjectDao.insertDefaultIfNoProjectExists],
     * for the same reason: closes the TOCTOU window between two concurrent seed callers without
     * needing a cross-Dao transaction. */
    @Query(
        """
        INSERT INTO counter (projectId, label, value, sortOrder, step, target)
        SELECT :projectId, :label, 0, :sortOrder, 1, NULL
        WHERE NOT EXISTS (SELECT 1 FROM counter WHERE projectId = :projectId AND label = :label)
        """,
    )
    suspend fun insertDefaultIfLabelMissing(projectId: Long, label: String, sortOrder: Int)

    /** Appends a counter at the end of the project's ordering, computing sortOrder from the
     * current max in the same statement SQLite executes atomically - avoids the read-then-write
     * race of computing "next sortOrder" from an app-level snapshot (e.g. a Compose-cached list
     * size), where two rapid inserts could both compute the same value. */
    @Query(
        """
        INSERT INTO counter (projectId, label, value, sortOrder, step, target)
        VALUES (:projectId, :label, 0, (SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM counter WHERE projectId = :projectId), 1, NULL)
        """,
    )
    suspend fun insertAppended(projectId: Long, label: String)

    @Query("UPDATE counter SET value = :value WHERE id = :id")
    suspend fun updateValue(id: Long, value: Int)

    /** Atomic +/- with clamping at 0, so the lock-screen notification (Phase C) can update the
     * DB directly from a BroadcastReceiver without a read-then-write race. */
    @Query("UPDATE counter SET value = MAX(0, value + :delta) WHERE id = :id")
    suspend fun incrementClamped(id: Long, delta: Int)

    @Query("UPDATE counter SET label = :label WHERE id = :id")
    suspend fun rename(id: Long, label: String)

    @Query("UPDATE counter SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun reorder(id: Long, sortOrder: Int)

    @Query("UPDATE counter SET value = 0 WHERE projectId = :projectId")
    suspend fun resetForProject(projectId: Long)

    @Query("UPDATE counter SET value = 0 WHERE id = :id")
    suspend fun resetOne(id: Long)
}
