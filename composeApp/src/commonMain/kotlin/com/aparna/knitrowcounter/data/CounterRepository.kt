package com.aparna.knitrowcounter.data

import kotlinx.coroutines.flow.Flow

/** Multi-project counters. Every method that touches counters takes the owning project id. */
class CounterRepository(private val database: AppDatabase) {

    private val projectDao = database.projectDao()
    private val counterDao = database.counterDao()

    /** First-launch only: creates the seeded default project if no project exists yet. */
    suspend fun ensureSeeded(): Long {
        val now = currentTimeMillis()
        projectDao.insert(Project(id = DEFAULT_PROJECT_ID, name = "Default", createdAt = now, lastOpenedAt = now))
        if (counterDao.countForProject(DEFAULT_PROJECT_ID) == 0) {
            counterDao.insert(Counter(projectId = DEFAULT_PROJECT_ID, label = "Row", sortOrder = 0))
            counterDao.insert(Counter(projectId = DEFAULT_PROJECT_ID, label = "Repeat", sortOrder = 1))
        }
        return DEFAULT_PROJECT_ID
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

    suspend fun deleteProject(project: Project) = projectDao.delete(project)

    suspend fun touchLastOpened(projectId: Long) = projectDao.touchLastOpened(projectId, currentTimeMillis())

    fun observeCounters(projectId: Long): Flow<List<Counter>> = counterDao.observeCounters(projectId)

    suspend fun addCounter(projectId: Long, label: String, sortOrder: Int) =
        counterDao.insert(Counter(projectId = projectId, label = label, sortOrder = sortOrder))

    suspend fun deleteCounter(counter: Counter) = counterDao.delete(counter)

    suspend fun renameCounter(counterId: Long, label: String) = counterDao.rename(counterId, label)

    suspend fun reorderCounter(counterId: Long, sortOrder: Int) = counterDao.reorder(counterId, sortOrder)

    suspend fun setValue(counterId: Long, value: Int) = counterDao.updateValue(counterId, value)

    suspend fun incrementClamped(counterId: Long, delta: Int) = counterDao.incrementClamped(counterId, delta)

    suspend fun resetProject(projectId: Long) = counterDao.resetForProject(projectId)

    suspend fun resetCounter(counterId: Long) = counterDao.resetOne(counterId)
}
