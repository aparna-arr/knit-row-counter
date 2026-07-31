package com.aparna.knitrowcounter.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A knitting project. v1 seeds exactly one ([DEFAULT_PROJECT_ID]) — the schema supports more,
 * multi-project UI is a later increment.
 */
@Entity(tableName = "project")
data class Project(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
)

/**
 * A single counter belonging to a project (e.g. "Row", "Repeat" — one project can have several,
 * for tracking color changes or pattern repeats alongside the main row count).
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
)

const val DEFAULT_PROJECT_ID = 1L
