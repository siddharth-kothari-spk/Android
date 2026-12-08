import Shared
import SwiftUI

/// `struct HomeView: View` with `@State` and a `switch` in `body` — the same
/// shape as `HomeScreen.kt`, written the way SwiftUI wants it.
///
/// The Compose side collects the store's `StateFlow`; here `HomeModel` has
/// already done that and `@State` observes it. Neither screen contains any
/// loading or retry logic of its own.
struct HomeView: View {
    @State private var model = HomeModel()
    @State private var path: [Repo] = []

    var body: some View {
        NavigationStack(path: $path) {
            content
                .navigationTitle("Popular Kotlin repos")
                .navigationBarTitleDisplayMode(.inline)
                .navigationDestination(for: Repo.self) { repo in
                    // Typed arguments, like the @Serializable route on Android.
                    DetailView(owner: repo.owner.login, name: repo.name)
                }
        }
    }

    /// The whole screen is a function of one state value. `@ViewBuilder` lets a
    /// `switch` return three different view types, the equivalent of the `when`
    /// in `HomeScreen`.
    @ViewBuilder
    private var content: some View {
        switch model.state {
        case .loading:
            ProgressView()
                .frame(maxWidth: .infinity, maxHeight: .infinity)

        case .failure(let message):
            VStack(spacing: 16) {
                Text(message)
                    .multilineTextAlignment(.center)
                Button("Retry") {
                    model.retry()
                }
                .buttonStyle(.borderedProminent)
            }
            .padding(24)
            .frame(maxWidth: .infinity, maxHeight: .infinity)

        case .success(let repos):
            List(repos, id: \.id) { repo in
                NavigationLink(value: repo) {
                    RepoRow(repo: repo)
                }
            }
            .listStyle(.plain)
        }
    }
}

private struct RepoRow: View {
    let repo: Repo

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(repo.fullName)
                .font(.headline)

            // `description` is already NSObject's own method, so the Kotlin
            // property arrives renamed with a trailing underscore. This is the
            // clearest example of interop leaking into the Swift side.
            if let description = repo.description_ {
                Text(description)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                    .lineLimit(2)
            }

            Text("★ \(repo.stars)  ·  \(repo.language ?? "unspecified")")
                .font(.caption)
                .foregroundStyle(.secondary)
                .padding(.top, 4)
        }
        .padding(.vertical, 4)
    }
}
