package com.aparna.knitrowcounter.data

import kotlinx.coroutines.flow.Flow

/** Row + Repeat counters for the single seeded project (see [DEFAULT_PROJECT_ID]). */
class CounterRepository(private val database: AppDatabase) {

    private val projectDao = database.projectDao()
    private val counterDao = database.counterDao()

    suspend fun ensureSeeded() {
        projectDao.insert(Project(id = DEFAULT_PROJECT_ID, name = "Default"))
        if (counterDao.countForProject(DEFAULT_PROJECT_ID) == 0) {
            counterDao.insert(Counter(projectId = DEFAULT_PROJECT_ID, label = "Row"))
            counterDao.insert(Counter(projectId = DEFAULT_PROJECT_ID, label = "Repeat"))
        }
    }

    fun observeCounters(): Flow<List<Counter>> = counterDao.observeCounters(DEFAULT_PROJECT_ID)

    suspend fun setValue(counterId: Long, value: Int) = counterDao.updateValue(counterId, value)
}
