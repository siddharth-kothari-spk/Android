# RepoBrowser

One small app, two platforms: a list screen that loads popular Kotlin
repositories from the public GitHub search API, a detail screen reached by
tapping a row, and loading / error / success states throughout.

- **Android** is Compose + Kotlin.
- **iOS** is native SwiftUI.
- **The business logic is written once**, in `shared/`, a Kotlin Multiplatform
  module compiled both into the Android app and into a `Shared.framework` the
  Xcode project links.

There is no Compose Multiplatform and no shared UI. The point of the project is
that every file has a counterpart on the other side, so you can read one and
recognise the other.

Setup and verification steps live in [`docs/SETUP.md`](docs/SETUP.md) — from an
empty machine to both apps observed on a device and a simulator, including the
failures that cost time.

How the shared logic got here, phase by phase, is in
[`docs/WORK-AND-DECISIONS.md`](docs/WORK-AND-DECISIONS.md): what each phase
changed, the proof it worked, and every decision with its pros and cons.

## File map

The iOS column is what runs that same piece of logic, or the Swift file that is
its counterpart.

| Kotlin file | Closest Swift counterpart | In the iOS app | What to notice |
| --- | --- | --- | --- |
| `shared/src/commonMain/.../data/Repo.kt` | `struct Repo: Decodable` with `CodingKeys` | listed in `HomeView.swift` | `@SerialName` is `CodingKeys`; property defaults make absent JSON fields free, like `decodeIfPresent`. |
| `shared/src/commonMain/.../data/GitHubApi.kt` | `protocol GitHubAPI` with `async throws` methods | reached through the store | An ordinary class over Ktor's `HttpClient`; `suspend fun` **is** `async throws` at the call site. |
| `shared/src/commonMain/.../data/ApiClient.kt` | `static let session` + shared `JSONDecoder` | `HomeModel.swift`, one line | Built once behind an `object` singleton, reached as `ApiClient.shared`. No engine is named, so Ktor uses OkHttp on Android and NSURLSession on iOS. |
| `shared/src/commonMain/.../data/RepoRepository.kt` | `struct RepoService` | `HomeModel.swift`, one line | Keeps transport details out of the store, so the store is testable without a network. |
| `shared/src/commonMain/.../ui/UiState.kt` | `enum ViewState<T> { case loading, success(T), failure(String) }` | `HomeModel.State` | A `sealed interface` gives exhaustive `when` on Android. Objective-C has no sealed classes, so the Swift side restates the cases as an enum. |
| `shared/src/commonMain/.../ui/HomeStore.kt` | `@MainActor final class HomeStore` with `reload()` | `HomeModel.swift` | The load/retry state machine, written once. The coroutine scope is injected: Android passes `viewModelScope`, iOS passes a scope it owns. |
| `shared/src/iosMain/.../ui/HomeStoreIos.kt` | `AnyCancellable`, a Combine `sink` | `HomeModel.swift` | The only interop written by hand: `observe(onChange:)` turns the `StateFlow` into a callback with a cancellable. SKIE does this for you, but not on this Kotlin version. |
| `shared/src/commonTest/.../ui/HomeStoreTest.kt` | `XCTestCase` with a stubbed `URLSession` | runs on the iOS simulator too | Six tests, Ktor's `MockEngine`, no network. Runs twice: on the JVM and on the simulator. |
| `app/src/main/java/com/example/repobrowser/MainActivity.kt` | `@main struct App` + the window's root `UIHostingController` | `RepoBrowserApp.swift` | `setContent {}` installs the Compose tree; `WindowGroup { HomeView() }` is the same job, one line. |
| `app/.../navigation/AppNavHost.kt` | `NavigationStack(path:)` + `navigationDestination(for:)` | `HomeView.swift` | Destinations are `@Serializable` values on Android; on iOS the row's `Repo` is the navigation value. Both are typed. |
| `app/.../ui/home/HomeViewModel.kt` | an `@Observable` wrapper around the store | `HomeModel.swift` | A thin wrapper either way: it owns the store, gives it a scope, and forwards `state` and `load()`. No business rules. |
| `app/.../ui/home/HomeScreen.kt` | `struct HomeView: View` with `@State` and a `switch` in `body` | `HomeView.swift` | `collectAsStateWithLifecycle()` replaces observation; `when` and `switch` pick one of three trees; `LazyColumn` is `List`, `Card` is a row. |
| `app/.../ui/detail/DetailScreen.kt` | `struct DetailView: View` with two `init` parameters | `DetailView.swift` | Navigation arguments arrive as ordinary function parameters — no unpacking a bundle. |
| `app/.../ui/theme/Theme.kt` | `.preferredColorScheme` plus your design-system wrapper | not needed | Material 3 colour scheme; light/dark follows the system automatically, which SwiftUI already does. |
| `app/src/main/AndroidManifest.xml` | `Info.plist` + `@main App` registration | generated `Info.plist` | No scene delegate, no launch storyboard. One `<activity>` is the whole Android app. |
| `app/build.gradle.kts` | target settings, deployment target, linked frameworks | `iosApp/iosApp.xcodeproj/project.pbxproj` | `namespace`/`applicationId` is your bundle id; `minSdk` is your deployment target. |
| `shared/build.gradle.kts` | `Package.swift` targets + building a framework | the Xcode build phase | One Kotlin source set: `iosArm64`/`iosSimulatorArm64` produce `Shared.framework`, and each dependency is declared once for both platforms. |
| `iosApp/iosApp.xcodeproj/project.pbxproj` | the project file itself | — | One app target, one UI test target, and a Run Script phase that builds the framework before compiling. |
| `iosApp/iosAppUITests/RepoBrowserUITests.swift` | `XCUITest` | — | `simctl` cannot tap, so the tap-through and back check lives here. |
| `gradle/libs.versions.toml` | `Package.swift` / `Package.resolved` | — | The version catalog: one place pins every dependency and plugin. |
| `app/src/main/res/values/` | `Localizable.strings`, `Assets.xcassets`, app icon set | — | Resources are the theme, strings, and launcher icon. |

## What the compiler does at the Kotlin/Swift edge

This is the part that is specific to Kotlin Multiplatform, and the part worth
reading before you add anything to `shared/`.

| Kotlin | Swift, after import | Consequence |
| --- | --- | --- |
| `suspend fun popularKotlinRepos()` | `func popularKotlinRepos() async throws` | Nothing to write: a coroutine is an `async` function. |
| `StateFlow<UiState<List<Repo>>>` | an opaque `StateFlow` protocol | SwiftUI cannot observe it, hence `observe(onChange:)` in `iosMain`. |
| `sealed interface UiState` | a `UiState` protocol with no members | Cases come back as `UiStateSuccess<T>` / `UiStateError` / `UiStateLoading` and must be matched with `as?`. |
| `object ApiClient` | `ApiClient.shared` | A Kotlin singleton is a class with a `shared` property. |
| `companion object` | `Repo.companion` | Same idea, per class. |
| `Int` / `Long` | `Int32` / `Int64` | `stars` is an `Int32` in Swift. |
| `List<T>` / `String?` | `[T]` / `String?` | Collections and nullability survive the crossing. |
| a property named `description` | `description_` | `NSObject` already owns `description`; `@SerialName`-style renames are not the only ones you get. |

## Verifying both apps

Full recipes, including the error state, are in
[`docs/SETUP.md`](docs/SETUP.md). The short version:

| Check | Android | iOS |
| --- | --- | --- |
| Shared logic | `./gradlew :shared:allTests` | same task, `iosSimulatorArm64Test` leg |
| Build and install | `./gradlew installDebug` | `xcodebuild -project iosApp/iosApp.xcodeproj -scheme RepoBrowser -destination 'platform=iOS Simulator,name=iPhone 18 Pro' build` |
| Success state | `adb shell am start -n com.example.repobrowser/.MainActivity` | `simctl launch` + `simctl io booted screenshot` |
| Tap through and back | `adb shell input tap …` | `xcodebuild test … -scheme RepoBrowser` |
| Error + Retry | airplane mode, then tap Retry | turn the **Mac's** Wi-Fi off — the simulator shares the host's network |

## Concept map

| Android / Compose | Swift / SwiftUI |
| --- | --- |
| `@Composable fun Foo()` | a `View`'s `body` (a function of state, re-invoked on change) |
| `Modifier.fillMaxWidth().padding(16.dp)` | `.frame(maxWidth: .infinity).padding(16)` |
| `remember { }` | `@State` (survives recomposition, not the process) |
| `StateFlow` + `collectAsStateWithLifecycle()` | `@Observable` type observed through `@State`/`@Environment` |
| `HomeStore` + `HomeViewModel` | `HomeModel` observing the same `HomeStore` |
| `viewModelScope.launch { }` | `.task { }` / a stored `Task` |
| `sealed interface` + `when` | `enum` with associated values + `switch` |
| `UiState.Success<T>` | `UiStateSuccess<T>` cast to a Swift enum case |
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
`minSdk` 24, `targetSdk` 37, Java 17 bytecode. On the iOS side: Xcode 27, Swift 5
language mode, deployment target 17.0 (the minimum for `@Observable`).
