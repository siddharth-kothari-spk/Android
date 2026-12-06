package com.example.repobrowser.ui

/**
 * The Swift equivalent is `enum ViewState<T> { case loading, success(T), failure(String) }`.
 *
 * A sealed interface gives exhaustive `when` branches at the call site, so the
 * compiler forces you to handle every state -- the same guarantee an exhaustive
 * Swift `switch` gives you.
 */
sealed interface UiState<out T> {

    data object Loading : UiState<Nothing>

    data class Success<T>(val data: T) : UiState<T>

    data class Error(val message: String) : UiState<Nothing>
}
