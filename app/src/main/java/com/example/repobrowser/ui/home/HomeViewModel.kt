package com.example.repobrowser.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.repobrowser.data.ApiClient
import com.example.repobrowser.data.RepoRepository
import com.example.repobrowser.ui.HomeStore

/**
 * The Swift equivalent of an `@Observable @MainActor final class HomeViewModel`
 * that wraps the shared store and exposes `private(set) var state`.
 *
 * There are no business rules left in this class. Everything about loading,
 * retrying and turning a failure into a message lives in [HomeStore], in
 * `commonMain`, so the iOS app runs exactly the same code. What stays here is
 * the one thing the shared module cannot own: an Android lifecycle.
 *
 * Differences worth noticing:
 *  - [viewModelScope] is handed to the store and cancelled automatically when
 *    the ViewModel is cleared, so there is no `Task` to cancel by hand.
 *  - The ViewModel survives configuration changes (rotation) because the
 *    framework retains it, not because anything here does.
 */
class HomeViewModel(repository: RepoRepository) : ViewModel() {

    private val store = HomeStore(repository, viewModelScope)

    val state = store.state

    init {
        store.load()
    }

    /** Called by the retry button. */
    fun load() = store.load()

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
