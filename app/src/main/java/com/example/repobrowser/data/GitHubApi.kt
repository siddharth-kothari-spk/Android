package com.example.repobrowser.data

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit turns this interface into an HTTP client. A `suspend` function is the
 * direct analogue of a Swift `async throws` method: callers `await` it and the
 * failure surfaces as an exception instead of a `Result`.
 */
interface GitHubApi {

    @GET("search/repositories")
    suspend fun searchRepositories(
        @Query("q") query: String,
        @Query("sort") sort: String = "stars",
        @Query("per_page") perPage: Int = 25,
    ): RepoSearchResponse
}
