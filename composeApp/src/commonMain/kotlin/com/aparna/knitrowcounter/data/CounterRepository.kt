package com.aparna.knitrowcounter.data

import kotlinx.coroutines.flow.Flow

/** Multi-project counters. Every method that touches counters takes the owning project id. */
class CounterRepository(private val database: AppDatabase, private val patternFileStore: PatternFileStore) {

    private val projectDao = database.projectDao()
    private val counterDao = database.counterDao()

    /** First-launch only: creates the seeded default project if NO project exists yet (any id) -
     * deliberately not "if id=1 doesn't exist", which would silently resurrect a project the user
     * had deleted (a real bug found in review: id=1 is free to reuse the moment its row is
     * deleted, so re-checking just that id re-seeds "Default" with fresh empty counters on the
     * next app start or project-list visit). Called from two independent places at startup
     * (KnitApplication + ProjectListViewModel) with no shared ordering guarantee, so both the
     * project insert and each counter insert push their "does this already exist" check into the
     * SQL statement itself rather than a separate Kotlin-level check-then-write, closing that
     * race without needing a cross-Dao transaction. */
    suspend fun ensureSeeded() {
        val now = currentTimeMillis()
        projectDao.insertDefaultIfNoProjectExists(DEFAULT_PROJECT_ID, "Default", now)
        if (projectDao.exists(DEFAULT_PROJECT_ID)) {
            counterDao.insertDefaultIfLabelMissing(DEFAULT_PROJECT_ID, "Row", 0)
            counterDao.insertDefaultIfLabelMissing(DEFAULT_PROJECT_ID, "Repeat", 1)
        }
    }

    fun observeProjects(): Flow<List<Project>> = projectDao.observeProjects()

    fun observeProject(projectId: Long): Flow<Project?> = projectDao.observeProject(projectId)

    suspend fun createProject(name: String): Long {
        val now = currentTimeMillis()
        val id = projectDao.insert(Project(name = name, createdAt = now, lastOpenedAt = now))
        counterDao.insert(Counter(projectId = id, label = "Row", sortOrder = 0))
        return id
    }

    suspend fun renameProject(projectId: Long, name: String) = projectDao.rename(projectId, name)

    /** Deletes the project row (its Counters and PatternAssets cascade-delete at the DB level via
     * ON DELETE CASCADE), plus the actual downloaded/imported files those PatternAssets and the
     * project's cached Ravelry photo pointed at - Room's cascade only cleans up rows, not files on
     * disk, so those were previously leaked permanently on every project deletion (found in
     * review). Files are collected *before* the DB delete since the rows (and their localPath
     * values) won't be queryable afterward. */
    suspend fun deleteProject(project: Project) {
        val assetPaths = patternDao.getAssets(project.id).map { it.localPath }
        projectDao.delete(project)
        assetPaths.forEach { patternFileStore.delete(it) }
        project.photoPath?.let { patternFileStore.delete(it) }
    }

    suspend fun touchLastOpened(projectId: Long) = projectDao.touchLastOpened(projectId, currentTimeMillis())

    fun observeCounters(projectId: Long): Flow<List<Counter>> = counterDao.observeCounters(projectId)

    suspend fun addCounter(projectId: Long, label: String) = counterDao.insertAppended(projectId, label)

    suspend fun deleteCounter(counter: Counter) = counterDao.delete(counter)

    suspend fun renameCounter(counterId: Long, label: String) = counterDao.rename(counterId, label)

    suspend fun reorderCounter(counterId: Long, sortOrder: Int) = counterDao.reorder(counterId, sortOrder)

    suspend fun setValue(counterId: Long, value: Int) = counterDao.updateValue(counterId, value)

    suspend fun incrementClamped(counterId: Long, delta: Int) = counterDao.incrementClamped(counterId, delta)

    suspend fun resetProject(projectId: Long) = counterDao.resetForProject(projectId)

    suspend fun resetCounter(counterId: Long) = counterDao.resetOne(counterId)

    suspend fun setRavelryLink(
        projectId: Long,
        ravelryPatternId: Long?,
        ravelryPatternName: String?,
        ravelryProjectId: Long?,
        photoPath: String?,
    ) = projectDao.setRavelryLink(projectId, ravelryPatternId, ravelryPatternName, ravelryProjectId, photoPath)

    private val patternDao = database.patternDao()

    fun observePatternAssets(projectId: Long): Flow<List<PatternAsset>> = patternDao.observeAssets(projectId)

    suspend fun addPatternAsset(
        projectId: Long,
        kind: PatternAssetKind,
        localPath: String,
        pageCount: Int,
    ): Long = patternDao.insertAsset(
        PatternAsset(projectId = projectId, kind = kind, localPath = localPath, pageCount = pageCount, addedAt = currentTimeMillis()),
    )

    suspend fun deletePatternAsset(asset: PatternAsset) {
        patternDao.deleteAsset(asset)
        patternFileStore.delete(asset.localPath)
    }

    suspend fun updatePatternAssetPageCount(id: Long, pageCount: Int) = patternDao.updatePageCount(id, pageCount)

    suspend fun getChartCalibration(assetId: Long, page: Int) = patternDao.getCalibration(assetId, page)

    fun observeChartCalibration(assetId: Long, page: Int) = patternDao.observeCalibration(assetId, page)

    suspend fun setChartCalibration(calibration: ChartCalibration) = patternDao.upsertCalibration(calibration)

    /** See [PatternDao.upsertAutoDetectedCalibration] - atomically no-ops if a manual calibration
     * already exists for this page, instead of a Kotlin-level read-then-write check that can race
     * against a manual save. */
    suspend fun setAutoDetectedChartCalibration(
        assetId: Long,
        page: Int,
        gridTopPx: Float,
        gridBottomPx: Float,
        rowCount: Int,
        bottomIsRowOne: Boolean,
    ) = patternDao.upsertAutoDetectedCalibration(assetId, page, gridTopPx, gridBottomPx, rowCount, bottomIsRowOne)

    suspend fun getRowMappings(assetId: Long, page: Int) = patternDao.getRowMappings(assetId, page)

    fun observeRowMappings(assetId: Long, page: Int) = patternDao.observeRowMappings(assetId, page)

    suspend fun setRowMappings(assetId: Long, page: Int, mappings: List<RowMapping>) =
        patternDao.replaceRowMappings(assetId, page, mappings)
}
