package com.aparna.knitrowcounter.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PatternDao {
    @Query("SELECT * FROM pattern_asset WHERE projectId = :projectId ORDER BY addedAt")
    fun observeAssets(projectId: Long): Flow<List<PatternAsset>>

    /** One-shot read of a project's assets, used to find their on-disk files before the DB rows
     * cascade-delete (e.g. when the owning project is deleted) - Room's ON DELETE CASCADE cleans
     * up the rows but has no way to touch files on disk, so callers must collect paths first. */
    @Query("SELECT * FROM pattern_asset WHERE projectId = :projectId")
    suspend fun getAssets(projectId: Long): List<PatternAsset>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAsset(asset: PatternAsset): Long

    @Delete
    suspend fun deleteAsset(asset: PatternAsset)

    @Query("UPDATE pattern_asset SET pageCount = :pageCount WHERE id = :id")
    suspend fun updatePageCount(id: Long, pageCount: Int)

    @Query("SELECT * FROM chart_calibration WHERE assetId = :assetId AND page = :page")
    suspend fun getCalibration(assetId: Long, page: Int): ChartCalibration?

    @Query("SELECT * FROM chart_calibration WHERE assetId = :assetId AND page = :page")
    fun observeCalibration(assetId: Long, page: Int): Flow<ChartCalibration?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCalibration(calibration: ChartCalibration)

    /**
     * Auto-detect's write path (as opposed to [upsertCalibration], used by manual saves, which
     * always wins unconditionally). A manual correction (`detected = 0`) must never be silently
     * overwritten by a later detection pass finishing after it - the plain read-then-write that
     * used to live in `ChartCalibrationViewModel.runAutoDetect` (`if (current?.detected == false)
     * return` before writing) checked a Kotlin-level snapshot of the calibration `Flow`, which
     * could be stale by the time the write actually happened (e.g. a slow detection pass finishing
     * just after a manual save that Room's `Flow` hadn't re-emitted yet), letting a stale-but-not-
     * yet-manual read proceed and clobber the manual save that raced ahead of it. This single
     * atomic UPSERT makes the "is this still safe to overwrite" check part of the same statement
     * as the write - either there's no row yet (insert an auto-detected one) or there's a row and
     * it's `detected != 0` (still an old auto-guess, safe to replace); any row with `detected = 0`
     * is left untouched by the `WHERE` clause on the conflict branch, full stop, no window for a
     * race in between.
     */
    @Query(
        """
        INSERT INTO chart_calibration (assetId, page, gridTopPx, gridBottomPx, rowCount, bottomIsRowOne, detected)
        VALUES (:assetId, :page, :gridTopPx, :gridBottomPx, :rowCount, :bottomIsRowOne, 1)
        ON CONFLICT(assetId, page) DO UPDATE SET
            gridTopPx = excluded.gridTopPx,
            gridBottomPx = excluded.gridBottomPx,
            rowCount = excluded.rowCount,
            detected = 1
        WHERE chart_calibration.detected != 0
        """,
    )
    suspend fun upsertAutoDetectedCalibration(
        assetId: Long,
        page: Int,
        gridTopPx: Float,
        gridBottomPx: Float,
        rowCount: Int,
        bottomIsRowOne: Boolean,
    )

    @Query("SELECT * FROM row_mapping WHERE assetId = :assetId AND page = :page ORDER BY rowNumber")
    suspend fun getRowMappings(assetId: Long, page: Int): List<RowMapping>

    @Query("SELECT * FROM row_mapping WHERE assetId = :assetId AND page = :page ORDER BY rowNumber")
    fun observeRowMappings(assetId: Long, page: Int): Flow<List<RowMapping>>

    @Query("DELETE FROM row_mapping WHERE assetId = :assetId AND page = :page")
    suspend fun clearRowMappings(assetId: Long, page: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRowMappings(mappings: List<RowMapping>)

    /** Wraps [clearRowMappings] + [insertRowMappings] in one Room transaction - as two separate
     * suspend calls, any Flow observer (`observeRowMappings`, feeding
     * `PatternViewerViewModel.uiState.rowMappings`) could see a transient empty list between them,
     * and a process death between the two would permanently lose the page's row mappings (cleared,
     * but the re-insert never lands). */
    @Transaction
    suspend fun replaceRowMappings(assetId: Long, page: Int, mappings: List<RowMapping>) {
        clearRowMappings(assetId, page)
        if (mappings.isNotEmpty()) insertRowMappings(mappings)
    }
}
