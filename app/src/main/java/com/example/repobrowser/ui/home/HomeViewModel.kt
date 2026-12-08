package com.example.repobrowser.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.repobrowser.data.ApiClient
import com.example.repobrowser.data.Repo
import com.example.repobrowser.data.RepoRepository
import com.example.repobrowser.ui.UiState
import io.ktor.client.plugins.ResponseException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException

/**
 * The Swift equivalent of an `@Observable @MainActor final class HomeViewModel`
 * that holds `private(set) var state: ViewState<[Repo]>`.
 *
 * Differences worth noticing:
 *  - The public state is a read-only [StateFlow]; only this class can emit.
 *  - [viewModelScope] is cancelled automatically when the ViewModel is cleared,
 *    so there is no `Task` to cancel by hand.
 *  - It survives configuration changes (rotation) because the ViewModel is
 *    retained by the framework, not recreated with the composable.
 */
class HomeViewModel(private val repository: RepoRepository) : ViewModel() {

    private val _state = MutableStateFlow<UiState<List<Repo>>>(UiState.Loading)
    val state: StateFlow<UiState<List<Repo>>> = _state.asStateFlow()

    init {
        load()
    }

    /** Called by the retry button and by `init`. */
    fun load() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            val result: UiState<List<Repo>> = try {
                UiState.Success(repository.popularKotlinRepos())
            } catch (e: IOException) {
                UiState.Error(e.message ?: "Network unavailable")
            } catch (e: ResponseException) {
                // Ktor's counterpart of Retrofit's HttpException: any non-2xx
                // answer, carrying the status the server actually returned.
                UiState.Error("HTTP ${e.response.status.value}: ${e.response.status.description}")
            }
            // Deliberately no `catch (Exception)`: anything else is a bug in our own
            // code (a decoding mismatch, say) and should crash loudly. A blanket catch
            // would also swallow CancellationException, which breaks coroutine
            // cancellation -- the equivalent of catching a Swift Task's cancellation
            // and reporting it as a network failure.
            _state.value = result
        }
    }

    companion object {
        /**
         * Manual dependency injection: `viewModel(factory = ...)` in the screen
         * uses this to build the ViewModel with its repository. This is the
         * pattern Hilt generates for you once the app grows.
         */
        val Factory = viewModelFactory {
            initializer {
                HomeViewModel(RepoRepository(ApiClient.gitHubApi))
            }
        }
    }
}
