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
