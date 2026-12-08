package com.example.repobrowser.ui

import com.example.repobrowser.data.Repo
import com.example.repobrowser.data.RepoRepository
import io.ktor.client.plugins.ResponseException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.io.IOException

/**
 * The whole load/retry state machine, in `commonMain`.
 *
 * The Swift equivalent is an `@Observable @MainActor final class HomeStore`
 * holding `private(set) var state: ViewState<[Repo]>` with a `reload()` method.
 *
 * Two deliberate choices:
 *  - The scope is a constructor parameter instead of a hardcoded
 *    `viewModelScope`. `viewModelScope` is an Android-only extension, so the
 *    shared code cannot name it; Android passes its ViewModel scope, iOS passes
 *    its own. Cancelling that scope cancels the in-flight request, which is the
 *    same thing a cancelled Swift `Task` does.
 *  - [state] is a read-only [StateFlow] backed by a private [MutableStateFlow]:
 *    only this class can emit.
 */
class HomeStore(
    private val repository: RepoRepository,
    private val scope: CoroutineScope,
) {

    private val _state = MutableStateFlow<UiState<List<Repo>>>(UiState.Loading)
    val state: StateFlow<UiState<List<Repo>>> = _state.asStateFlow()

    /** Called on first show and by the retry button. */
    fun load() {
        _state.value = UiState.Loading
        scope.launch { _state.value = fetch() }
    }

    private suspend fun fetch(): UiState<List<Repo>> = try {
        UiState.Success(repository.popularKotlinRepos())
    } catch (e: IOException) {
        // kotlinx.io's IOException: it is java.io.IOException on Android and the
        // Ktor/Native equivalent on iOS, so one catch covers both. A wrong host,
        // no network or a timeout all land here.
        UiState.Error(e.message ?: "Network unavailable")
    } catch (e: ResponseException) {
        // Non-2xx answers, because ApiClient sets expectSuccess. Carries the
        // status the server actually returned.
        UiState.Error("HTTP ${e.response.status.value}: ${e.response.status.description}")
    }
    // Deliberately no `catch (Exception)`: anything else is a bug in our own
    // code (a decoding mismatch, say) and should crash loudly. A blanket catch
    // would also swallow CancellationException, which breaks coroutine
    // cancellation -- the equivalent of catching a Swift Task's cancellation
    // and reporting it as a network failure.
}
