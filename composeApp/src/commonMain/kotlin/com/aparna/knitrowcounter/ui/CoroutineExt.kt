package com.aparna.knitrowcounter.ui

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * `launch { block() }` that degrades instead of crashing the app if [block] throws.
 *
 * DB-mutating ViewModel actions across this app (increment/rename/delete/etc. in
 * `RowCounterViewModel`, `ProjectListViewModel`, `PatternViewerViewModel`) used to call suspend
 * repository functions directly inside `viewModelScope.launch` with no failure handling. Room/
 * SQLite calls don't normally throw on the happy path, but a full disk, a corrupted DB file, or
 * (for file-touching actions like project deletion) an I/O error would throw an exception that -
 * since `viewModelScope`'s `SupervisorJob` doesn't suppress it - crashes the app rather than
 * degrading gracefully. `CancellationException` is deliberately rethrown, not swallowed: catching
 * it here would break structured concurrency (a coroutine cancelled by its scope going away should
 * actually cancel, not silently "succeed").
 *
 * Most of these actions have nothing user-actionable to show on failure (there's no realistic fix
 * for "the database threw" from a rename dialog), so this swallows rather than surfaces - callers
 * that *do* have something worth telling the user (e.g. [ProjectListViewModel.deleteProject],
 * which touches the filesystem and is the single most consequential action in this app) should
 * catch and surface explicitly instead of using this helper.
 */
fun CoroutineScope.launchCatching(block: suspend () -> Unit) {
    launch {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Swallowed deliberately - see doc comment above. Nothing user-actionable to show.
        }
    }
}
