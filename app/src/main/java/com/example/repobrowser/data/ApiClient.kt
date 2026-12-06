package com.example.repobrowser.data

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Single place where the network stack is built. In a larger app this becomes a
 * Hilt module; the shape is the same as a lazy `static let session: URLSession`
 * plus a shared JSONDecoder in Swift.
 */
object ApiClient {

    private val json = Json {
        ignoreUnknownKeys = true // tolerate fields the API adds later
    }

    val gitHubApi: GitHubApi = Retrofit.Builder()
        .baseUrl("https://api.github.com/")
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(GitHubApi::class.java)
}
