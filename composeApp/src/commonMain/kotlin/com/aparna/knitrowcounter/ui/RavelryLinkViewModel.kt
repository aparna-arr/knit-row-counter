package com.aparna.knitrowcounter.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aparna.knitrowcounter.data.CounterRepository
import com.aparna.knitrowcounter.data.PatternAsset
import com.aparna.knitrowcounter.data.PatternAssetKind
import com.aparna.knitrowcounter.data.PatternFileStore
import com.aparna.knitrowcounter.data.RavelrySettingsStore
import com.aparna.knitrowcounter.ravelry.RavelryClient
import com.aparna.knitrowcounter.ravelry.RavelryProjectSummary
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.readRawBytes
import io.ktor.http.contentLength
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

/** What the user can pick from to link a local project to Ravelry (feature 6). */
data class RavelryLinkUiState(
    val loading: Boolean = false,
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
            _uiState.value = _uiState.value.copy(loading = true, error = null)
            val client = RavelryClient(credentials.accessKeyUsername, credentials.accessKeyPassword)
            runCatching { client.myProjects(credentials.accountUsername) }
                .onSuccess { projects ->
                    _uiState.value = RavelryLinkUiState(loading = false, projects = projects)
                }
                .onFailure { error ->
                    _uiState.value = RavelryLinkUiState(loading = false, error = error.message ?: "Load failed")
                }
            client.close()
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
        viewModelScope.launch {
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

            _uiState.value = _uiState.value.copy(loading = true, error = null)
            val client = RavelryClient(credentials.accessKeyUsername, credentials.accessKeyPassword)
            runCatching {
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
                val http = HttpClient()
                val bytes = try {
                    val response = http.get(secureUrl)
                    val declaredLength = response.contentLength()
                    require(declaredLength == null || declaredLength <= MAX_DOWNLOAD_BYTES) {
                        "Pattern file too large (max ${MAX_DOWNLOAD_BYTES / (1024 * 1024)}MB)"
                    }
                    val body = response.readRawBytes()
                    require(body.size <= MAX_DOWNLOAD_BYTES) {
                        "Pattern file too large (max ${MAX_DOWNLOAD_BYTES / (1024 * 1024)}MB)"
                    }
                    body
                } finally {
                    http.close()
                }
                val path = patternFileStore.save(bytes, "pattern-$patternId.pdf")
                repository.addPatternAsset(projectId, PatternAssetKind.PDF, path, pageCount = 0)
                detail.name
            }
                .onSuccess { name ->
                    _uiState.value = _uiState.value.copy(loading = false, message = "Downloaded \"$name\"")
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(loading = false, error = error.message ?: "Download failed")
                }
            client.close()
        }
    }
}
