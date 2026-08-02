package com.aparna.knitrowcounter.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aparna.knitrowcounter.data.CounterRepository
import com.aparna.knitrowcounter.data.PatternAsset
import com.aparna.knitrowcounter.data.PatternAssetKind
import com.aparna.knitrowcounter.data.PatternFileStore
import com.aparna.knitrowcounter.data.RavelrySettingsStore
import com.aparna.knitrowcounter.ravelry.RavelryProjectSummary
import com.aparna.knitrowcounter.ravelry.downloadUrlBytes
import com.aparna.knitrowcounter.ravelry.withRavelryClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Generous but bounded cap on a downloaded pattern PDF - guards against an unexpectedly huge
 * (or malformed/looping) response consuming unbounded memory before it's ever validated. */
private const val MAX_DOWNLOAD_BYTES = 50L * 1024 * 1024

/** What the user can pick from to link a local project to Ravelry (feature 6).
 *
 * [loadingProjects] and [downloadingPdf] are deliberately separate flags, not one shared
 * `loading` - they used to be one field, which meant `loadProjects()` and `downloadPatternPdf()`
 * running concurrently (e.g. tapping "Retry" while a download is in flight) could have whichever
 * call finished last silently flip the single flag to `false` while the other operation was still
 * running, re-enabling its button early. */
data class RavelryLinkUiState(
    val loadingProjects: Boolean = false,
    val downloadingPdf: Boolean = false,
    val projects: List<RavelryProjectSummary> = emptyList(),
    val error: String? = null,
    val message: String? = null,
    val notConfigured: Boolean = false,
)

class RavelryLinkViewModel(
    private val repository: CounterRepository,
    private val ravelrySettingsStore: RavelrySettingsStore,
    private val patternFileStore: PatternFileStore,
    private val projectId: Long,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RavelryLinkUiState())
    val uiState: StateFlow<RavelryLinkUiState> = _uiState.asStateFlow()

    // Guards downloadPatternPdf against overlapping calls: the existing PatternAssetKind.PDF
    // check only catches a file that's *already saved*, not two in-flight downloads racing each
    // other (e.g. a double-tap on "Download") before either has reached the save step - both
    // would pass the "already downloaded" check, both hit the network, and both attempt to save
    // the same path. viewModelScope is single-threaded for a given ViewModel's coroutine
    // launches in practice, but the check-then-launch itself isn't atomic without this flag.
    private var downloading = false

    val patternAssets: StateFlow<List<PatternAsset>> = repository.observePatternAssets(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadProjects()
    }

    fun loadProjects() {
        viewModelScope.launch {
            val credentials = ravelrySettingsStore.observeCredentials().first()
            if (!credentials.isConfigured || credentials.accountUsername.isBlank()) {
                _uiState.value = RavelryLinkUiState(notConfigured = true)
                return@launch
            }
            _uiState.value = _uiState.value.copy(loadingProjects = true, error = null)
            withRavelryClient(credentials.accessKeyUsername, credentials.accessKeyPassword) { client ->
                client.myProjects(credentials.accountUsername)
            }
                .onSuccess { projects ->
                    _uiState.value = RavelryLinkUiState(loadingProjects = false, projects = projects)
                }
                .onFailure { error ->
                    _uiState.value = RavelryLinkUiState(loadingProjects = false, error = error.message ?: "Load failed")
                }
        }
    }

    fun link(summary: RavelryProjectSummary) {
        viewModelScope.launch {
            repository.setRavelryLink(
                projectId = projectId,
                ravelryPatternId = summary.patternId,
                ravelryPatternName = summary.patternName,
                ravelryProjectId = summary.id,
                photoPath = null,
            )
            _uiState.value = _uiState.value.copy(
                message = "Linked to ${summary.patternName ?: summary.name ?: "Ravelry project"}",
            )
        }
    }

    /**
     * Downloads the linked pattern's PDF and registers it as a [PatternAssetKind.PDF] asset.
     *
     * Prefers `download_location` (a direct authenticated URL on free Ravelry-hosted patterns,
     * no rate limit) over `generate_download_link`, which is capped at 100 requests/day per the
     * API docs. Downloads once and reuses the stored file thereafter.
     */
    fun downloadPatternPdf() {
        // Set synchronously, before viewModelScope.launch even dispatches - not inside the
        // coroutine after its first suspend point. The three checks below (credentials, linked
        // pattern, already-downloaded) are themselves suspending reads; setting the guard only
        // after they complete would leave a window where a second tap arriving mid-check passes
        // all the same checks and starts a second concurrent download. Setting it here, before
        // any suspension, closes that window completely.
        if (downloading) return
        downloading = true
        viewModelScope.launch {
            try {
                val credentials = ravelrySettingsStore.observeCredentials().first()
                if (!credentials.isConfigured) {
                    _uiState.value = _uiState.value.copy(notConfigured = true)
                    return@launch
                }
                val project = repository.observeProject(projectId).first()
                val patternId = project?.ravelryPatternId
                if (patternId == null) {
                    _uiState.value = _uiState.value.copy(error = "Link a Ravelry pattern first")
                    return@launch
                }
                val existing = repository.observePatternAssets(projectId).first()
                if (existing.any { it.kind == PatternAssetKind.PDF }) {
                    _uiState.value = _uiState.value.copy(message = "PDF already downloaded")
                    return@launch
                }

                _uiState.value = _uiState.value.copy(downloadingPdf = true, error = null)
                withRavelryClient(credentials.accessKeyUsername, credentials.accessKeyPassword) { client ->
                    val detail = client.pattern(patternId)
                    val location = detail.downloadLocation
                        ?: error("This pattern has no download available")
                    if (location.type != "ravelry") {
                        error("Pattern is hosted externally (${location.type}) — download it in a browser")
                    }
                    // Ravelry's API returns download_location.url as plain http:// even though the
                    // endpoint itself serves https (verified 2026-08-01: curl -I over https on the
                    // same path 302s to a signed https download URL). Android's default network
                    // security config blocks cleartext by default (targetSdk 28+), so http:// as-is
                    // fails with "CLEARTEXT communication ... not permitted" - found via on-device
                    // verification of a real download, not simulated.
                    val secureUrl = location.url.replaceFirst("http://", "https://")
                    val bytes = downloadUrlBytes(secureUrl, MAX_DOWNLOAD_BYTES)
                    val path = patternFileStore.save(bytes, "pattern-$patternId.pdf")
                    repository.addPatternAsset(projectId, PatternAssetKind.PDF, path, pageCount = 0)
                    detail.name
                }
                    .onSuccess { name ->
                        _uiState.value = _uiState.value.copy(downloadingPdf = false, message = "Downloaded \"$name\"")
                    }
                    .onFailure { error ->
                        _uiState.value = _uiState.value.copy(downloadingPdf = false, error = error.message ?: "Download failed")
                    }
            } finally {
                downloading = false
            }
        }
    }
}
