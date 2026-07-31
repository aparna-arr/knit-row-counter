package com.aparna.knitrowcounter.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(project: Project): Long
}

@Dao
interface CounterDao {
    @Query("SELECT * FROM counter WHERE projectId = :projectId ORDER BY id")
    fun observeCounters(projectId: Long): Flow<List<Counter>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(counter: Counter): Long

    @Query("SELECT COUNT(*) FROM counter WHERE projectId = :projectId")
    suspend fun countForProject(projectId: Long): Int

    @Query("UPDATE counter SET value = :value WHERE id = :id")
    suspend fun updateValue(id: Long, value: Int)
}
