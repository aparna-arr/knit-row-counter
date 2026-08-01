package com.aparna.knitrowcounter.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A knitting project. v1 seeded exactly one ([DEFAULT_PROJECT_ID]); as of v2 multiple named
 * projects are first-class (see [com.aparna.knitrowcounter.data.ProjectDao]).
 */
@Entity(tableName = "project")
data class Project(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val createdAt: Long = 0,
    val lastOpenedAt: Long = 0,
    val notes: String? = null,
)

/**
 * A single counter belonging to a project (e.g. "Row", "Repeat", or any user-defined label — one
 * project can have several, for tracking color changes, sections, or pattern repeats alongside
 * the main row count).
 */
@Entity(
    tableName = "counter",
    foreignKeys = [
        ForeignKey(
            entity = Project::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("projectId")],
)
data class Counter(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val projectId: Long,
    val label: String,
    val value: Int = 0,
    val sortOrder: Int = 0,
    val step: Int = 1,
    val target: Int? = null,
)

const val DEFAULT_PROJECT_ID = 1L
