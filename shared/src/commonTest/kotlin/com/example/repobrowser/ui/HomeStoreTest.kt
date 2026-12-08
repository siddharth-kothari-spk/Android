package com.example.repobrowser.ui

import com.example.repobrowser.data.GitHubApi
import com.example.repobrowser.data.Repo
import com.example.repobrowser.data.RepoRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * These tests are the payoff of moving the logic into `commonMain`: they run on
 * every target the module builds for -- the JVM (no emulator, no device) and the
 * iOS simulator -- from one file.
 *
 * MockEngine stands in for the network, so nothing here touches GitHub. That is
 * the same trick as injecting a fake `URLSession`/`URLProtocol` in a Swift test,
 * except the client is a constructor parameter rather than a global.
 */
class HomeStoreTest {

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    /** A store wired to [engine] instead of the real network stack. */
    private fun storeWith(engine: MockEngine): HomeStore {
        // Same configuration as ApiClient, minus the engine: that pairing is the
        // only thing the two have to keep in agreement.
        val client = HttpClient(engine) {
            expectSuccess = true
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }
        // A real dispatcher rather than `runTest`'s virtual-time one: MockEngine
        // answers on its own thread, so advancing virtual time returns before the
        // request has finished. awaitSettled() waits for the actual emission.
        return HomeStore(RepoRepository(GitHubApi(client)), CoroutineScope(Dispatchers.Default))
    }

    /**
     * Suspends until the store leaves [UiState.Loading], then returns that state.
     * One settle, not a fixed sleep -- so a slower simulator changes nothing but
     * the wall-clock time.
     */
    private suspend fun HomeStore.awaitSettled(): UiState<List<Repo>> =
        state.first { it !is UiState.Loading }

    @Test
    fun starts_in_the_loading_state() = runTest {
        val store = storeWith(MockEngine { respond(GITHUB_JSON, HttpStatusCode.OK, jsonHeaders) })

        assertEquals(UiState.Loading, store.state.value)
    }

    @Test
    fun success_carries_the_decoded_repos() = runTest {
        val store = storeWith(MockEngine { respond(GITHUB_JSON, HttpStatusCode.OK, jsonHeaders) })

        store.load()

        // assertIs narrows (and its contract lets the compiler treat the result
        // as a Success) -- the analogue of
        // `guard case let .success(repos) = state else { XCTFail() }`.
        val repos = assertIs<UiState.Success<List<Repo>>>(store.awaitSettled()).data
        assertEquals(2, repos.size)
        assertEquals("square/okhttp", repos[0].fullName)
        assertEquals(67234, repos[0].stars)
        // ownerLogin is computed, so this also proves the nested Owner object
        // decoded.
        assertEquals("square", repos[0].ownerLogin)
        assertEquals("square", repos[0].owner.login)
    }

    @Test
    fun a_non_2xx_answer_becomes_an_error_message() = runTest {
        // expectSuccess = true is what makes this an exception instead of a body
        // we would happily try to decode.
        val store = storeWith(
            MockEngine { respond("""{"message":"rate limited"}""", HttpStatusCode.UnprocessableEntity, jsonHeaders) },
        )

        store.load()

        val error = assertIs<UiState.Error>(store.awaitSettled())
        assertTrue(error.message.startsWith("HTTP 422"), "unexpected message: ${error.message}")
    }

    @Test
    fun a_server_error_keeps_the_status_the_server_sent() = runTest {
        val store = storeWith(MockEngine { respond("", HttpStatusCode.InternalServerError) })

        store.load()

        val error = assertIs<UiState.Error>(store.awaitSettled())
        assertTrue(error.message.startsWith("HTTP 500"), "unexpected message: ${error.message}")
    }

    @Test
    fun a_failed_connection_becomes_an_error_message() = runTest {
        // The plane-mode case, without the emulator: the engine throws instead
        // of answering, which is what OkHttp does with no network and what
        // NSURLSession does on iOS.
        val store = storeWith(MockEngine { throw IOException("Network is unreachable") })

        store.load()

        val error = assertIs<UiState.Error>(store.awaitSettled())
        assertTrue(error.message.contains("Network is unreachable"), "unexpected message: ${error.message}")
    }

    @Test
    fun load_after_a_failure_recovers() = runTest {
        // What the Retry button does: the same load(), called again.
        var calls = 0
        val engine = MockEngine {
            calls += 1
            if (calls == 1) {
                respond("", HttpStatusCode.InternalServerError)
            } else {
                respond(GITHUB_JSON, HttpStatusCode.OK, jsonHeaders)
            }
        }
        val store = storeWith(engine)

        store.load()
        assertIs<UiState.Error>(store.awaitSettled())

        store.load()
        assertEquals(2, assertIs<UiState.Success<List<Repo>>>(store.awaitSettled()).data.size)
    }

    private companion object {
        /** Shaped like GitHub's /search/repositories answer, trimmed to the fields we decode. */
        const val GITHUB_JSON = """
            {
              "total_count": 2,
              "incomplete_results": false,
              "items": [
                {
                  "id": 2549859,
                  "name": "okhttp",
                  "full_name": "square/okhttp",
                  "description": "Square's meticulous HTTP client for the JVM, Android, and GraalVM.",
                  "stargazers_count": 67234,
                  "language": "Kotlin",
                  "owner": { "login": "square", "avatar_url": "https://avatars.githubusercontent.com/u/82592?v=4" }
                },
                {
                  "id": 5152285,
                  "name": "kotlin",
                  "full_name": "JetBrains/kotlin",
                  "stargazers_count": 48,
                  "language": "Kotlin",
                  "owner": { "login": "JetBrains" }
                }
              ]
            }
        """
    }
}
