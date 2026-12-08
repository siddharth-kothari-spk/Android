import Observation
import Shared

/// The Swift counterpart of `HomeViewModel` — except that the rules are not
/// written here. `HomeStore` in `:shared` already owns loading, retrying and
/// turning a failure into a message, so this class only adapts it to SwiftUI.
///
/// Two pieces of interop to notice:
///
///  - `HomeStore.state` is a Kotlin `StateFlow`, which imports as an opaque
///    protocol. `observe(onChange:)` is the hand-written bridge in `iosMain`,
///    and the `Cancellable` it returns is the same shape as a Combine
///    `AnyCancellable`.
///  - Objective-C has no sealed classes, so `UiState` arrives as a protocol with
///    no cases. `convert` restores the exhaustiveness SwiftUI wants by casting
///    once, in one place.
@Observable @MainActor
final class HomeModel {

    /// The three cases of `UiState`, restated so `switch` is exhaustive again.
    enum State {
        case loading
        case success([Repo])
        case failure(String)
    }

    private(set) var state: State = .loading

    private let store: HomeStore
    // Not view state, so not observed. `nonisolated(unsafe)` so `deinit` can
    // cancel it: deinit is never actor-isolated, and the only thing ever done
    // with this handle is `Job.cancel()`, which is safe from any thread.
    @ObservationIgnored nonisolated(unsafe) private var observation: Cancellable?

    init() {
        // Android hands the store `viewModelScope`; iOS has no such thing, so the
        // shared module exports a main-thread scope for this purpose.
        let store = HomeStore(
            repository: RepoRepository(api: ApiClient.shared.gitHubApi),
            scope: HomeStoreIosKt.mainScope()
        )
        self.store = store
        observation = store.observe { [weak self] kotlinState in
            let converted = HomeModel.convert(kotlinState)
            // The bridge already calls back on the main thread; hopping through
            // the actor is what makes that visible to the compiler.
            Task { @MainActor in self?.state = converted }
        }
        store.load()
    }

    /// Called by the retry button. The store does the same `load()` Android calls.
    func retry() {
        store.load()
    }

    deinit {
        observation?.cancel()
    }

    /// The one place that knows about the Objective-C erasure: `List<Repo>`
    /// arrives as `NSArray`, and each case is a cast rather than an enum case.
    nonisolated private static func convert(_ state: any UiState) -> State {
        if let success = state as? UiStateSuccess<AnyObject> {
            return .success(success.data as? [Repo] ?? [])
        }
        if let failure = state as? UiStateError {
            return .failure(failure.message)
        }
        return .loading
    }
}
