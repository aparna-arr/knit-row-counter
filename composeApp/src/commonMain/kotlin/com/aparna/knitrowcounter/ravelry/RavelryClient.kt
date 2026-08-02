package com.aparna.knitrowcounter.ravelry

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BasicAuthCredentials
import io.ktor.client.plugins.auth.providers.basic
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.readRawBytes
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Thrown by [bodyOrThrow] when Ravelry returns a non-2xx status - the default Ktor
 * [HttpClient] doesn't `expectSuccess`, so without this an error response (which doesn't match
 * any of this file's `@Serializable` success schemas) would otherwise reach `.body<T>()` and
 * surface as an opaque `SerializationException` ("missing field X") instead of a message that
 * actually explains what went wrong. */
class RavelryApiException(val status: Int, message: String) : Exception(message)

private suspend inline fun <reified T> HttpResponse.bodyOrThrow(): T {
    if (!status.isSuccess()) {
        val message = when (status.value) {
            401, 403 -> "Ravelry rejected these credentials"
            404 -> "Not found on Ravelry"
            429 -> "Rate limited by Ravelry - try again later"
            in 500..599 -> "Ravelry server error (${status.value})"
            else -> "Ravelry request failed (${status.value})"
        }
        throw RavelryApiException(status.value, message)
    }
    return body()
}

/**
 * Constructs a [RavelryClient], runs [block], and always closes it - the
 * construct/try/close-with-CancellationException-rethrow shape every call site in this app needs
 * (`RavelryLinkViewModel.loadProjects`/`downloadPatternPdf`, `SettingsViewModel.connectRavelry`
 * all repeated this by hand before this helper existed). Using `runCatching` directly around a
 * suspend block is a documented trap here: it catches `Throwable`, which includes
 * `CancellationException` - swallowing it breaks structured concurrency (a coroutine cancelled by
 * its scope going away would otherwise silently "succeed" or "fail" instead of actually
 * cancelling). This helper catches only real failures and always rethrows cancellation.
 */
suspend fun <T> withRavelryClient(
    username: String,
    password: String,
    block: suspend (RavelryClient) -> T,
): Result<T> {
    val client = RavelryClient(username, password)
    return try {
        Result.success(block(client))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    } finally {
        client.close()
    }
}

/**
 * Plain (unauthenticated) bounded download, for URLs that are already-signed/pre-authenticated
 * (e.g. Ravelry's `download_location.url`) and don't need the Basic Auth [RavelryClient] carries.
 * A short-lived [HttpClient] instance, not [RavelryClient]'s, since no credentials apply here.
 *
 * Rejects anything over [maxBytes] via the `Content-Length` header where present, and again after
 * reading (in case the header was absent or wrong) - guards against an unexpectedly huge response
 * consuming unbounded memory before it's ever validated.
 */
suspend fun downloadUrlBytes(url: String, maxBytes: Long): ByteArray {
    val http = HttpClient()
    try {
        val response = http.get(url)
        if (!response.status.isSuccess()) {
            throw RavelryApiException(response.status.value, "Download failed (${response.status.value})")
        }
        val declaredLength = response.contentLength()
        require(declaredLength == null || declaredLength <= maxBytes) {
            "File too large (max ${maxBytes / (1024 * 1024)}MB)"
        }
        val body = response.readRawBytes()
        require(body.size <= maxBytes) { "File too large (max ${maxBytes / (1024 * 1024)}MB)" }
        return body
    } finally {
        http.close()
    }
}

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
        http.get("https://api.ravelry.com/current_user.json").bodyOrThrow()

    /** Each result already carries pattern_id + pattern_name — no separate pattern lookup needed. */
    suspend fun myProjects(ravelryUsername: String): List<RavelryProjectSummary> =
        http.get("https://api.ravelry.com/projects/$ravelryUsername/list.json")
            .bodyOrThrow<ProjectListResponse>().projects

    suspend fun librarySearch(ravelryUsername: String): List<RavelryVolume> =
        http.get("https://api.ravelry.com/people/$ravelryUsername/library/search.json")
            .bodyOrThrow<LibrarySearchResponse>().volumes

    suspend fun pattern(patternId: Long): RavelryPatternDetail =
        http.get("https://api.ravelry.com/patterns/$patternId.json")
            .bodyOrThrow<PatternResponse>().pattern

    /** Respects the documented 100-requests/day cap on this endpoint. NOT CURRENTLY CALLED
     * ANYWHERE - [com.aparna.knitrowcounter.ui.RavelryLinkViewModel.downloadPatternPdf] uses
     * `download_location` instead (unrated, see its doc comment) and this method exists for the
     * library-download path (patterns without a `download_location`) which isn't wired up yet.
     * Caller MUST persist the result (or otherwise avoid re-requesting an already-downloaded
     * file) before this is used for real - there is no cache anywhere in this codebase enforcing
     * the daily cap; that's the caller's responsibility until one exists. */
    suspend fun generateDownloadLink(productAttachmentId: Long): DownloadLink =
        http.post("https://api.ravelry.com/product_attachments/$productAttachmentId/generate_download_link.json")
            .bodyOrThrow<DownloadLinkResponse>().download_link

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
