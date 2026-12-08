package com.example.repobrowser.data

import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Single place where the network stack is built, on every platform. In a larger
 * app this becomes a Hilt module; the shape is the same as a lazy
 * `static let session: URLSession` plus a shared JSONDecoder in Swift.
 */
object ApiClient {

    private val json = Json {
        ignoreUnknownKeys = true // tolerate fields the API adds later
    }

    private val client = HttpClient {
        // Retrofit threw on non-2xx answers; without this Ktor would hand the
        // error body back as if it were a success. With it, a 403 raises
        // ClientRequestException and a 5xx raises ServerResponseException.
        expectSuccess = true
        install(ContentNegotiation) {
            json(json)
        }
    }

    val gitHubApi: GitHubApi = GitHubApi(client)
}
