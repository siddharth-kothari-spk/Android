# RepoBrowser

A small Compose + Kotlin reference app: one list screen that loads popular
Kotlin repositories from the public GitHub search API, one detail screen reached
by tapping a row, and loading / error / success states throughout.

It exists so you can read Android code the way you read your own Swift code:
every file below is the near-equivalent of a file you would already have in an
iOS project.

The models, the HTTP client and the load/retry state machine already live in
`shared/`, a Kotlin Multiplatform module compiled for both Android and an iOS
framework. `app/` is the Android UI on top of it.

Setup, build, emulator and verification steps live in
[`docs/SETUP.md`](docs/SETUP.md) — from an empty machine to all three states
witnessed on a device.

## File map

| File | Closest Swift counterpart | What to notice |
| --- | --- | --- |
| `app/src/main/AndroidManifest.xml` | `Info.plist` + `@main App` registration | No scene delegate, no launch storyboard. One `<activity>` is the whole app. |
| `app/src/main/java/com/example/repobrowser/MainActivity.kt` | `@main struct App` + the window's root `UIHostingController` | `setContent {}` installs the Compose tree as the window's content. No `viewDidLoad`, no `deinit`. |
| `app/src/main/java/com/example/repobrowser/navigation/AppNavHost.kt` | `NavigationStack(path:)` + `navigationDestination(for:)` | Destinations are `@Serializable` values, so arguments are typed and compile-checked instead of string keys. |
| `shared/src/commonMain/kotlin/com/example/repobrowser/ui/UiState.kt` | `enum ViewState<T> { case loading, success(T), failure(String) }` | A `sealed interface` gives you exhaustive `when` at the call site, the same guarantee an exhaustive Swift `switch` gives. Shared, so both apps map the same three cases onto their own views. |
| `shared/src/commonMain/kotlin/com/example/repobrowser/ui/HomeStore.kt` | `@MainActor final class HomeStore` with `private(set) var state` and a `reload()` | The load/retry state machine, written once in `commonMain`. The coroutine scope is injected: Android passes `viewModelScope`, iOS passes its own. |
| `app/src/main/java/com/example/repobrowser/ui/home/HomeViewModel.kt` | an `@Observable` wrapper around that store | A thin wrapper: it owns the store, gives it `viewModelScope`, and forwards `state` and `load()`. It holds no business rules. |
| `app/src/main/java/com/example/repobrowser/ui/home/HomeScreen.kt` | `struct HomeView: View` with `@State` and a `switch` in `body` | `collectAsStateWithLifecycle()` replaces observation; `when` picks one of three trees; `LazyColumn` is `List`, `Card` is a tappable row. |
| `app/src/main/java/com/example/repobrowser/ui/detail/DetailScreen.kt` | `struct DetailView: View` with two `init` parameters | Navigation arguments arrive as ordinary function parameters — no unpacking a bundle. |
| `app/src/main/java/com/example/repobrowser/ui/theme/Theme.kt` | `.preferredColorScheme` plus your design-system wrapper | Material 3 colour scheme; light/dark follows the system automatically. |
| `shared/src/commonMain/kotlin/com/example/repobrowser/data/Repo.kt` | `struct Repo: Decodable` with `CodingKeys` | `@SerialName` is `CodingKeys`; property defaults make absent JSON fields free, like `decodeIfPresent`. |
| `shared/src/commonMain/kotlin/com/example/repobrowser/data/GitHubApi.kt` | `protocol GitHubAPI` with `async throws` methods | An ordinary class over Ktor's `HttpClient`; `suspend fun` **is** `async throws` at the call site. |
| `shared/src/commonMain/kotlin/com/example/repobrowser/data/ApiClient.kt` | `static let session` + shared `JSONDecoder` | Built once behind an `object` singleton. No engine is named, so Ktor uses OkHttp on Android and NSURLSession on iOS. |
| `shared/src/commonMain/kotlin/com/example/repobrowser/data/RepoRepository.kt` | `struct RepoService` | Keeps transport details out of the store, so the store is testable without a network. |
| `app/build.gradle.kts` | Target settings, deployment target, `Info.plist`, linked frameworks | `namespace`/`applicationId` is your bundle id; `minSdk` is your deployment target. |
| `shared/build.gradle.kts` | `Package.swift` targets + building a framework | One Kotlin source set: `iosArm64`/`iosSimulatorArm64` produce `Shared.framework`, and each dependency is declared once for both platforms. |
| `gradle/libs.versions.toml` | `Package.swift` / `Package.resolved` | The version catalog: one place pins every dependency and plugin. |
| `app/src/main/res/values/` | `Localizable.strings`, `Assets.xcassets`, app icon set | Resources are the theme, strings, and launcher icon. |

## Concept map

| Android / Compose | Swift / SwiftUI |
| --- | --- |
| `@Composable fun Foo()` | a `View`'s `body` (a function of state, re-invoked on change) |
| `Modifier.fillMaxWidth().padding(16.dp)` | `.frame(maxWidth: .infinity).padding(16)` |
| `remember { }` | `@State` (survives recomposition, not the process) |
| `StateFlow` + `collectAsStateWithLifecycle()` | `@Observable` type observed through `@State`/`@Environment` |
| `viewModelScope.launch { }` | `.task { }` / a stored `Task` |
| `sealed interface` | `enum` with associated values |
| `LaunchedEffect(key)` | `.task(id:)` / `.onAppear` |
| `DisposableEffect` | `.onDisappear` + `deinit` |
| `LazyColumn { items(list, key = …) }` | `List` / `LazyVStack` with `id:` |
| `@Preview` | `#Preview` |
| Gradle build variant (`debug`/`release`) | Xcode configuration + scheme |
| `Activity` | `UIViewController` — but with Compose you write one and never touch it again |

## Toolchain

AGP 9.5.3 (built-in Kotlin support, so no `org.jetbrains.kotlin.android`
plugin), Gradle 9.9.3, Kotlin 2.4.21 with the Multiplatform plugin,
Compose BOM 2026.11.01, Navigation 2.10.2, Ktor 3.6.1 + kotlinx.serialization
1.13.0 (Retrofit is JVM-only and cannot live in `commonMain`). `compileSdk` 37.1,
`minSdk` 24, `targetSdk` 37, Java 17 bytecode.
