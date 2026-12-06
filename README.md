# RepoBrowser

A small Compose + Kotlin reference app: one list screen that loads popular
Kotlin repositories from the public GitHub search API, one detail screen reached
by tapping a row, and loading / error / success states throughout.

It exists so you can read Android code the way you read your own Swift code:
every file below is the near-equivalent of a file you would already have in an
iOS project.

```
./gradlew installDebug        # build + install on a running emulator/device
```

Requires `JAVA_HOME` pointing at a JDK 17+ and `ANDROID_HOME` at an installed
SDK with `platforms;android-37.1` and `build-tools;36.0.0`.

A virtual device named `repobrowser_api37` (API 37 arm64) is already created:

```
$ANDROID_HOME/emulator/emulator -avd repobrowser_api37 &
adb shell am start -n com.example.repobrowser/.MainActivity
```

## File map

| Kotlin file | Closest Swift counterpart | What to notice |
| --- | --- | --- |
| `app/src/main/AndroidManifest.xml` | `Info.plist` + `@main App` registration | No scene delegate, no launch storyboard. One `<activity>` is the whole app. |
| `MainActivity.kt` | `@main struct App` + the window's root `UIHostingController` | `setContent {}` installs the Compose tree as the window's content. No `viewDidLoad`, no `deinit`. |
| `navigation/AppNavHost.kt` | `NavigationStack(path:)` + `navigationDestination(for:)` | Destinations are `@Serializable` values, so arguments are typed and compile-checked instead of string keys. |
| `ui/UiState.kt` | `enum ViewState<T> { case loading, success(T), failure(String) }` | A `sealed interface` gives you exhaustive `when` at the call site, the same guarantee an exhaustive Swift `switch` gives. |
| `ui/home/HomeViewModel.kt` | `@Observable @MainActor final class HomeViewModel` holding `private(set) var state` | Public state is a read-only `StateFlow`; `viewModelScope` cancels itself, so there is no `Task` to cancel by hand; the instance survives rotation. |
| `ui/home/HomeScreen.kt` | `struct HomeView: View` with `@State` and a `switch` in `body` | `collectAsStateWithLifecycle()` replaces observation; `when` picks one of three trees; `LazyColumn` is `List`, `Card` is a tappable row. |
| `ui/detail/DetailScreen.kt` | `struct DetailView: View` with two `init` parameters | Navigation arguments arrive as ordinary function parameters — no unpacking a bundle. |
| `ui/theme/Theme.kt` | `.preferredColorScheme` plus your design-system wrapper | Material 3 colour scheme; light/dark follows the system automatically. |
| `data/Repo.kt` | `struct Repo: Decodable` with `CodingKeys` | `@SerialName` is `CodingKeys`; property defaults make absent JSON fields free, like `decodeIfPresent`. |
| `data/GitHubApi.kt` | `protocol GitHubAPI` with `async throws` methods | Retrofit generates the implementation; `suspend fun` **is** `async throws` at the call site. |
| `data/ApiClient.kt` | `static let session` + shared `JSONDecoder` | Built once behind an `object` singleton: `ignoreUnknownKeys` is the one decoding option that matters, and it lives in a single shared `Json`. |
| `data/RepoRepository.kt` | `struct RepoService` | Keeps transport details out of the ViewModel, so the ViewModel is testable without a network. |
| `app/build.gradle.kts` | Target settings, deployment target, `Info.plist`, linked frameworks | `namespace`/`applicationId` is your bundle id; `minSdk` is your deployment target. |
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
plugin), Gradle 9.9.3, Kotlin 2.4.21, Compose BOM 2026.11.01, Navigation 2.10.2,
Retrofit 3.0.0 + kotlinx.serialization 1.13.0. `compileSdk` 37.1, `minSdk` 24,
`targetSdk` 37, Java 17 bytecode.
