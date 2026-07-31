package com.aparna.knitrowcounter.ravelry

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BasicAuthCredentials
import io.ktor.client.plugins.auth.providers.basic
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Proof-of-life Ravelry client — personal-key Basic Auth only (full account access, single-user).
 * See docs/ravelry-api.md for the auth model and the OAuth2 future-goal notes.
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

    fun close() = http.close()
}

@Serializable
data class CurrentUserResponse(val user: RavelryUser)

@Serializable
data class RavelryUser(val id: Long, val username: String)
