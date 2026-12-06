package com.example.repobrowser.data

/**
 * Keeps the ViewModel independent of Retrofit specifics. Same role as a
 * repository/service struct in Swift: the ViewModel depends on this, not on
 * URLSession or the wire models of a specific backend.
 */
class RepoRepository(private val api: GitHubApi) {

    suspend fun popularKotlinRepos(): List<Repo> =
        api.searchRepositories(query = "language:kotlin").items
}
