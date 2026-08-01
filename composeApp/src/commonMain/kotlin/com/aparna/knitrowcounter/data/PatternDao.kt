package com.aparna.knitrowcounter.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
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

    @Query("SELECT * FROM row_mapping WHERE assetId = :assetId AND page = :page ORDER BY rowNumber")
    suspend fun getRowMappings(assetId: Long, page: Int): List<RowMapping>

    @Query("SELECT * FROM row_mapping WHERE assetId = :assetId AND page = :page ORDER BY rowNumber")
    fun observeRowMappings(assetId: Long, page: Int): Flow<List<RowMapping>>

    @Query("DELETE FROM row_mapping WHERE assetId = :assetId AND page = :page")
    suspend fun clearRowMappings(assetId: Long, page: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRowMappings(mappings: List<RowMapping>)
}
