package com.example.repobrowser.ui

import com.example.repobrowser.data.Repo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

/**
 * The iOS side of the store, and the one piece of interop that has no automatic
 * answer.
 *
 * Kotlin `StateFlow` does not import into Swift as anything observable: the
 * framework hands back a protocol, and nothing in SwiftUI reacts to it. SKIE
 * solves this, but it does not yet support this project's Kotlin version, so the
 * bridge is hand-written -- and it is small enough that writing it by hand is
 * arguably clearer than a plugin would be.
 *
 * `Flow.collect` is a `suspend` function, so it cannot be called from Swift
 * directly. Wrapping it in a `launch` on the main dispatcher turns it into an
 * ordinary callback, and [Cancellable] gives that callback the same "cancel when
 * I am done" shape as a Combine `AnyCancellable`.
 */
class Cancellable internal constructor(private val job: Job) {
    fun cancel() = job.cancel()
}

/**
 * Calls [onChange] with the current state immediately, then again on every
 * emission, on the main thread.
 *
 * Imports into Swift as `store.observe(onChange:)`, because Kotlin/Native exposes
 * extension functions as methods on the receiver's class.
 */
fun HomeStore.observe(onChange: (UiState<List<Repo>>) -> Unit): Cancellable {
    val job = CoroutineScope(Dispatchers.Main).launch {
        state.collect { onChange(it) }
    }
    return Cancellable(job)
}

/**
 * The scope an iOS caller hands to [HomeStore]. Android can say
 * `viewModelScope`; Swift has no equivalent, so the store's constructor takes a
 * scope and the platform supplies one.
 *
 * `MainScope()` is a scope with `Dispatchers.Main` and a `SupervisorJob`, the
 * same dispatcher `@MainActor` code runs on, so state changes arrive where
 * SwiftUI expects them.
 */
fun mainScope(): CoroutineScope = MainScope()
