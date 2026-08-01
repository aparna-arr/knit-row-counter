package com.aparna.knitrowcounter.notification

import com.aparna.knitrowcounter.KnitApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

/**
 * Long-lived (application-scoped) collector that keeps the lock-screen notification in sync with
 * the user's "show it" preference and whichever project was last opened. Runs for the lifetime of
 * the process, not tied to any Activity - the whole point of Phase A's application container.
 */
class LockScreenCounterController(private val app: KnitApplication) {

    private val notifier by lazy { CounterNotifier(app) }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun start(scope: CoroutineScope) {
        scope.launch {
            app.notificationPreferenceStore.observeEnabled()
                .flatMapLatest { enabled ->
                    if (!enabled) {
                        flowOf(null)
                    } else {
                        app.activeProjectStore.observeActiveProjectId().flatMapLatest { projectId ->
                            if (projectId == null) {
                                flowOf(null)
                            } else {
                                combine(
                                    app.repository.observeProject(projectId),
                                    app.repository.observeCounters(projectId),
                                ) { project, counters ->
                                    if (project == null || counters.isEmpty()) null else project to counters
                                }
                            }
                        }
                    }
                }
                .collectLatest { state ->
                    if (state == null) {
                        notifier.cancel()
                    } else {
                        val (project, counters) = state
                        notifier.show(project, counters)
                    }
                }
        }
    }
}
