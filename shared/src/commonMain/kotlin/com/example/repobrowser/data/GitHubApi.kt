package com.example.repobrowser.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter

/**
 * Retrofit's replacement. Retrofit generates an implementation from an
 * annotated interface on the JVM, which cannot happen in commonMain, so this is
 * an ordinary class calling [HttpClient] directly.
 *
 * `suspend fun` is unchanged and still the analogue of a Swift `async throws`
 * method: callers `await` it and a failure surfaces as a thrown exception.
 *
 * No engine is named here. Ktor picks OkHttp from the Android classpath and
 * Darwin (NSURLSession) from the iOS one, which is why this one file serves
 * both platforms.
 */
class GitHubApi(private val client: HttpClient) {

    suspend fun searchRepositories(query: String): List<Repo> =
        client.get("https://api.github.com/search/repositories") {
            parameter("q", query)
            parameter("sort", "stars")
            parameter("per_page", 25)
        }.body<RepoSearchResponse>().items
}
