package com.aparna.knitrowcounter.ravelry

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BasicAuthCredentials
import io.ktor.client.plugins.auth.providers.basic
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Personal-key Basic Auth only (full account access, single-user) — see docs/ravelry-api.md for
 * the auth model and the OAuth2 future-goal notes.
 *
 * `username`/`password` here are the API access-key credentials, NOT the account's real Ravelry
 * username — the real username (needed in the URL path for [myProjects]/[librarySearch]) comes
 * back from [currentUser].
 */
class RavelryClient(username: String, password: String) {

    private val http = HttpClient {
        install(Auth) {
            basic {
                credentials { BasicAuthCredentials(username, password) }
                sendWithoutRequest { true }
            }
        }
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    suspend fun currentUser(): CurrentUserResponse =
        http.get("https://api.ravelry.com/current_user.json").body()

    /** Each result already carries pattern_id + pattern_name — no separate pattern lookup needed. */
    suspend fun myProjects(ravelryUsername: String): List<RavelryProjectSummary> =
        http.get("https://api.ravelry.com/projects/$ravelryUsername/list.json")
            .body<ProjectListResponse>().projects

    suspend fun librarySearch(ravelryUsername: String): List<RavelryVolume> =
        http.get("https://api.ravelry.com/people/$ravelryUsername/library/search.json")
            .body<LibrarySearchResponse>().volumes

    suspend fun pattern(patternId: Long): RavelryPatternDetail =
        http.get("https://api.ravelry.com/patterns/$patternId.json")
            .body<PatternResponse>().pattern

    /** Respects the documented 100-requests/day cap on this endpoint. NOT CURRENTLY CALLED
     * ANYWHERE - [com.aparna.knitrowcounter.ui.RavelryLinkViewModel.downloadPatternPdf] uses
     * `download_location` instead (unrated, see its doc comment) and this method exists for the
     * library-download path (patterns without a `download_location`) which isn't wired up yet.
     * Caller MUST persist the result (or otherwise avoid re-requesting an already-downloaded
     * file) before this is used for real - there is no cache anywhere in this codebase enforcing
     * the daily cap; that's the caller's responsibility until one exists. */
    suspend fun generateDownloadLink(productAttachmentId: Long): DownloadLink =
        http.post("https://api.ravelry.com/product_attachments/$productAttachmentId/generate_download_link.json")
            .body<DownloadLinkResponse>().download_link

    fun close() = http.close()
}

@Serializable
data class CurrentUserResponse(val user: RavelryUser)

@Serializable
data class RavelryUser(val id: Long, val username: String)

@Serializable
private data class ProjectListResponse(val projects: List<RavelryProjectSummary>)

@Serializable
data class RavelryProjectSummary(
    val id: Long,
    val name: String? = null,
    @SerialName("pattern_id") val patternId: Long? = null,
    @SerialName("pattern_name") val patternName: String? = null,
)

@Serializable
private data class LibrarySearchResponse(val volumes: List<RavelryVolume>)

@Serializable
data class RavelryVolume(
    val id: Long,
    @SerialName("pattern_id") val patternId: Long? = null,
    @SerialName("volume_attachments") val volumeAttachments: List<VolumeAttachment> = emptyList(),
)

@Serializable
data class VolumeAttachment(
    @SerialName("product_attachment_id") val productAttachmentId: Long,
)

@Serializable
private data class PatternResponse(val pattern: RavelryPatternDetail)

@Serializable
data class RavelryPatternDetail(
    val id: Long,
    val name: String,
    val free: Boolean = false,
    val downloadable: Boolean = false,
    @SerialName("pdf_in_library") val pdfInLibrary: Boolean = false,
    @SerialName("download_location") val downloadLocation: DownloadLocation? = null,
)

@Serializable
data class DownloadLocation(val type: String, val free: Boolean, val url: String)

@Serializable
private data class DownloadLinkResponse(val download_link: DownloadLink)

@Serializable
data class DownloadLink(val url: String, @SerialName("expires_at") val expiresAt: String? = null)
