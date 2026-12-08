package com.example.repobrowser.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Wire model decoded by kotlinx.serialization. `@SerialName` is the equivalent
 * of a Swift `CodingKeys` case, and `ignoreUnknownKeys = true` (set in
 * [ApiClient]) is the equivalent of Decodable ignoring extra JSON fields.
 *
 * Defaults make missing optional fields harmless -- GitHub can omit
 * `description` or `language` entirely.
 *
 * This class lives in commonMain, so both the Android app and the iOS app
 * decode GitHub's JSON with this exact declaration.
 */
@Serializable
data class Repo(
    val id: Long,
    val name: String,
    @SerialName("full_name") val fullName: String,
    val description: String? = null,
    @SerialName("stargazers_count") val stars: Int = 0,
    val language: String? = null,
    val owner: Owner = Owner(),
) {
    @Serializable
    data class Owner(val login: String = "")

    /** Convenience so the UI never has to reach into [owner] itself. */
    val ownerLogin: String get() = owner.login
}

@Serializable
data class RepoSearchResponse(
    val items: List<Repo> = emptyList(),
)
