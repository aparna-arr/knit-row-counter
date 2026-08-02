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
    val ravelryPatternId: Long? = null,
    val ravelryPatternName: String? = null,
    val ravelryProjectId: Long? = null,
    val photoPath: String? = null,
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

/** A PDF or image (PNG/JPEG screenshot) imported for a project's pattern. */
@Entity(
    tableName = "pattern_asset",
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
data class PatternAsset(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val projectId: Long,
    val kind: PatternAssetKind,
    val localPath: String,
    val pageCount: Int,
    val addedAt: Long,
)

enum class PatternAssetKind { PDF, IMAGE }

/**
 * A knitting chart's row-grid position on one page of a [PatternAsset], in rendered-bitmap pixel
 * coordinates. [detected] distinguishes an automatic grid-detection guess (Phase D5) from a
 * user-entered/corrected value - manual values must never be silently overwritten by a later
 * detection pass.
 */
@Entity(
    tableName = "chart_calibration",
    foreignKeys = [
        ForeignKey(
            entity = PatternAsset::class,
            parentColumns = ["id"],
            childColumns = ["assetId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("assetId", "page", unique = true)],
)
data class ChartCalibration(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val assetId: Long,
    val page: Int,
    val gridTopPx: Float,
    val gridBottomPx: Float,
    val rowCount: Int,
    /** Knitting charts are conventionally read bottom-up (row 1 at the bottom). */
    val bottomIsRowOne: Boolean = true,
    val detected: Boolean,
)

/** One written-instruction row's location on a page, e.g. from "Row 12: k2, p2 ..." text.
 * The unique (assetId, page, rowNumber) index (added in schema v4) makes
 * [PatternDao.insertRowMappings]'s `OnConflictStrategy.REPLACE` collapse duplicate inserts for the
 * same row number instead of accumulating them - closes a check-then-insert race where
 * `PatternViewerViewModel.ensureRowMappingsDetected` could be triggered twice for the same page
 * (e.g. rapid page-forward-then-back) before either insert landed. */
@Entity(
    tableName = "row_mapping",
    foreignKeys = [
        ForeignKey(
            entity = PatternAsset::class,
            parentColumns = ["id"],
            childColumns = ["assetId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("assetId", "page"),
        Index("assetId", "page", "rowNumber", unique = true),
    ],
)
data class RowMapping(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val assetId: Long,
    val page: Int,
    val rowNumber: Int,
    val lineRectTop: Float,
    val lineRectBottom: Float,
)
