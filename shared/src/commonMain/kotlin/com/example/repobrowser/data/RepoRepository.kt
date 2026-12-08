package com.example.repobrowser.data

/**
 * Keeps the caller independent of HTTP specifics. Same role as a
 * repository/service struct in Swift: the caller depends on this, not on
 * URLSession or the wire models of a specific backend.
 *
 * Shared, so the Android and iOS apps ask for the same list the same way.
 */
class RepoRepository(private val api: GitHubApi) {

    suspend fun popularKotlinRepos(): List<Repo> =
        api.searchRepositories(query = "language:kotlin")
}
